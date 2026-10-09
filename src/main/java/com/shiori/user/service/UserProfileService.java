package com.shiori.user.service;

import com.shiori.auth.dto.response.NicknameCheckResponse;
import com.shiori.auth.service.LogoutService;
import com.shiori.emotion.entity.Emotion;
import com.shiori.emotion.repository.EmotionRepository;
import com.shiori.genre.entity.Genre;
import com.shiori.genre.repository.GenreRepository;
import com.shiori.global.exception.BusinessException;
import com.shiori.global.exception.ErrorCode;
import com.shiori.user.dto.request.UpdateMyProfileRequest;
import com.shiori.user.dto.request.UpdatePasswordRequest;
import com.shiori.user.dto.response.MyProfileResponse;
import com.shiori.user.entity.AuthProvider;
import com.shiori.user.entity.User;
import com.shiori.user.event.UserPreferencesChangedEvent;
import com.shiori.user.repository.PasswordChangeAttemptRepository;
import com.shiori.user.repository.UserRepository;
import com.shiori.search.event.UserSearchIndexChangedEvent;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@Transactional(readOnly = true)
public class UserProfileService {

    private final PasswordEncoder passwordEncoder;
    private final LogoutService logoutService;
    private final ApplicationEventPublisher eventPublisher;

    private final UserRepository userRepository;
    private final GenreRepository genreRepository;
    private final EmotionRepository emotionRepository;
    private final PasswordChangeAttemptRepository
            passwordChangeAttemptRepository;

    public UserProfileService(
            UserRepository userRepository,
            GenreRepository genreRepository,
            EmotionRepository emotionRepository,
            PasswordEncoder passwordEncoder,
            LogoutService logoutService,
            PasswordChangeAttemptRepository passwordChangeAttemptRepository,
            ApplicationEventPublisher eventPublisher
    ) {
        this.userRepository = userRepository;
        this.genreRepository = genreRepository;
        this.emotionRepository = emotionRepository;
        this.passwordEncoder = passwordEncoder;
        this.logoutService = logoutService;
        this.eventPublisher = eventPublisher;
        this.passwordChangeAttemptRepository =
                passwordChangeAttemptRepository;
    }

    public MyProfileResponse getMyProfile(Long userId) {
        return MyProfileResponse.from(findActiveUser(userId));
    }

    public NicknameCheckResponse checkNickname(
            Long userId,
            String nickname
    ) {
        User user = findActiveUser(userId);

        boolean available =
                nickname.equals(user.getNickname())
                        || !userRepository.existsByNicknameAndIdNot(
                        nickname,
                        userId
                );

        return new NicknameCheckResponse(available);
    }

    @Transactional
    public MyProfileResponse updateMyProfile(
            Long userId,
            UpdateMyProfileRequest request
    ) {
        User user = findActiveUser(userId);

        validateNickname(userId, user, request.nickname());

        Set<Long> previousGenreIds = user.getGenres().stream()
                .map(Genre::getId)
                .collect(Collectors.toSet());
        Set<Long> previousEmotionIds = user.getEmotions().stream()
                .map(Emotion::getId)
                .collect(Collectors.toSet());

        if (request.genreIds() != null) {
            user.selectGenres(findGenres(request.genreIds()));
        }

        if (request.emotionIds() != null) {
            user.selectEmotions(findEmotions(request.emotionIds()));
        }

        user.updateProfile(
                request.nickname(),
                request.bio(),
                request.monthlyGoal()
        );
        eventPublisher.publishEvent(
                new UserSearchIndexChangedEvent(userId)
        );

        boolean preferencesChanged =
                (request.genreIds() != null
                        && !previousGenreIds.equals(request.genreIds()))
                        || (request.emotionIds() != null
                        && !previousEmotionIds.equals(request.emotionIds()));

        if (preferencesChanged) {
            eventPublisher.publishEvent(new UserPreferencesChangedEvent(userId));
        }

        return MyProfileResponse.from(user);
    }

    @Transactional
    public void updatePassword(
            Long userId,
            UpdatePasswordRequest request,
            String clientIp
    ) {
        User user = findActiveUser(userId);

        if (user.getProvider() != AuthProvider.LOCAL) {
            throw new BusinessException(
                    ErrorCode.SOCIAL_ACCOUNT_ONLY
            );
        }

        if (passwordChangeAttemptRepository.isBlocked(
                userId,
                clientIp
        )) {
            throw new BusinessException(
                    ErrorCode.TOO_MANY_REQUESTS
            );
        }

        if (!passwordEncoder.matches(
                request.currentPassword(),
                user.getPassword()
        )) {
            boolean blocked =
                    passwordChangeAttemptRepository.recordFailure(
                            userId,
                            clientIp
                    );

            if (blocked) {
                throw new BusinessException(
                        ErrorCode.TOO_MANY_REQUESTS
                );
            }

            throw new BusinessException(
                    ErrorCode.PASSWORD_MISMATCH
            );
        }

        user.updatePassword(
                passwordEncoder.encode(
                        request.newPassword()
                )
        );

        passwordChangeAttemptRepository.clearUserFailures(userId);
        logoutService.logout(userId);
    }

    @Transactional
    public void withdraw(Long userId) {
        User user = findActiveUser(userId);

        user.withdraw();
        logoutService.logout(userId);
        eventPublisher.publishEvent(
                new UserSearchIndexChangedEvent(userId)
        );
    }

    private User findActiveUser(Long userId) {
        return userRepository
                .findByIdAndDeletedAtIsNull(userId)
                .orElseThrow(
                        () -> new BusinessException(
                                ErrorCode.USER_NOT_FOUND
                        )
                );
    }

    private void validateNickname(
            Long userId,
            User user,
            String nickname
    ) {
        if (nickname == null) {
            return;
        }

        if (nickname.isBlank()) {
            throw invalidField(
                    "nickname",
                    "닉네임을 입력해 주세요."
            );
        }

        if (nickname.equals(user.getNickname())) {
            return;
        }

        if (userRepository.existsByNicknameAndIdNot(
                nickname,
                userId
        )) {
            throw new BusinessException(
                    ErrorCode.DUPLICATE_NICKNAME,
                    Map.of(
                            "nickname",
                            ErrorCode.DUPLICATE_NICKNAME.getMessage()
                    )
            );
        }
    }

    private Set<Genre> findGenres(Set<Long> genreIds) {
        Set<Genre> genres = new HashSet<>(
                genreRepository.findAllById(genreIds)
        );

        if (genres.size() != genreIds.size()) {
            throw invalidField(
                    "genreIds",
                    "존재하지 않는 장르가 포함되어 있습니다."
            );
        }

        boolean containsUnclassified = genres.stream()
                .anyMatch(genre -> genre.getCode() == -1);

        if (containsUnclassified) {
            throw invalidField(
                    "genreIds",
                    "미분류 장르는 선택할 수 없습니다."
            );
        }

        return genres;
    }

    private Set<Emotion> findEmotions(Set<Long> emotionIds) {
        Set<Emotion> emotions = new HashSet<>(
                emotionRepository.findAllById(emotionIds)
        );

        if (emotions.size() != emotionIds.size()) {
            throw invalidField(
                    "emotionIds",
                    "존재하지 않는 감정이 포함되어 있습니다."
            );
        }

        return emotions;
    }

    private BusinessException invalidField(
            String field,
            String message
    ) {
        return new BusinessException(
                ErrorCode.INVALID_INPUT,
                Map.of(field, message)
        );
    }
}
