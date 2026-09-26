package com.shiori.auth.service;

import com.shiori.auth.dto.request.SignupRequest;
import com.shiori.auth.dto.response.NicknameCheckResponse;
import com.shiori.auth.dto.response.SignupResponse;
import com.shiori.auth.event.SignupCompletedEvent;
import com.shiori.auth.repository.EmailVerificationRepository;
import com.shiori.emotion.entity.Emotion;
import com.shiori.emotion.repository.EmotionRepository;
import com.shiori.genre.entity.Genre;
import com.shiori.genre.repository.GenreRepository;
import com.shiori.global.exception.BusinessException;
import com.shiori.global.exception.ErrorCode;
import com.shiori.global.security.jwt.JwtTokenProvider;
import com.shiori.notification.entity.NotificationSettings;
import com.shiori.notification.repository.NotificationSettingsRepository;
import com.shiori.user.entity.User;
import com.shiori.user.repository.UserRepository;
import com.shiori.search.event.UserSearchIndexChangedEvent;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

@Service
public class SignupService {

    private final UserRepository userRepository;
    private final GenreRepository genreRepository;
    private final EmotionRepository emotionRepository;
    private final NotificationSettingsRepository
            notificationSettingsRepository;
    private final EmailVerificationRepository
            emailVerificationRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenProvider jwtTokenProvider;
    private final ApplicationEventPublisher eventPublisher;

    public SignupService(
            UserRepository userRepository,
            GenreRepository genreRepository,
            EmotionRepository emotionRepository,
            NotificationSettingsRepository
                    notificationSettingsRepository,
            EmailVerificationRepository
                    emailVerificationRepository,
            PasswordEncoder passwordEncoder,
            JwtTokenProvider jwtTokenProvider,
            ApplicationEventPublisher eventPublisher
    ) {
        this.userRepository = userRepository;
        this.genreRepository = genreRepository;
        this.emotionRepository = emotionRepository;
        this.notificationSettingsRepository =
                notificationSettingsRepository;
        this.emailVerificationRepository =
                emailVerificationRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtTokenProvider = jwtTokenProvider;
        this.eventPublisher = eventPublisher;
    }

    @Transactional
    public SignupResponse signup(SignupRequest request) {
        String email = request.email()
                .toLowerCase(Locale.ROOT);

        validateEmail(email);
        validateNickname(request.nickname());

        Set<Genre> genres = findGenres(request.genreIds());
        Set<Emotion> emotions =
                findEmotions(request.emotionIds());

        User user = User.createLocal(
                email,
                passwordEncoder.encode(request.password()),
                request.nickname(),
                request.birthYear().shortValue(),
                request.gender(),
                request.monthlyGoal()
        );

        user.selectGenres(genres);
        user.selectEmotions(emotions);

        User savedUser = userRepository.saveAndFlush(user);

        eventPublisher.publishEvent(
                new UserSearchIndexChangedEvent(savedUser.getId())
        );

        NotificationSettings settings =
                NotificationSettings.createDefault(savedUser);

        notificationSettingsRepository.save(settings);

        String accessToken =
                jwtTokenProvider.createAccessToken(
                        savedUser.getId().toString(),
                        savedUser.getRole().name()
                );

        eventPublisher.publishEvent(
                new SignupCompletedEvent(email)
        );

        return new SignupResponse(
                savedUser.getId(),
                savedUser.getNickname(),
                accessToken
        );
    }

    private void validateEmail(String email) {
        if (userRepository.existsByEmail(email)) {
            throw new BusinessException(
                    ErrorCode.DUPLICATE_EMAIL,
                    Map.of(
                            "email",
                            ErrorCode.DUPLICATE_EMAIL.getMessage()
                    )
            );
        }

        if (!emailVerificationRepository.isVerified(email)) {
            throw new BusinessException(
                    ErrorCode.EMAIL_NOT_VERIFIED,
                    Map.of(
                            "email",
                            "이메일 인증을 완료해 주세요."
                    )
            );
        }
    }

    private void validateNickname(String nickname) {
        if (userRepository.existsByNickname(nickname)) {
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

        boolean containsUnclassifiedGenre =
                genres.stream()
                        .anyMatch(genre ->
                                genre.getCode() == -1
                        );

        if (containsUnclassifiedGenre) {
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

    @Transactional(readOnly = true)
    public NicknameCheckResponse checkNickname(
            String nickname
    ) {
        boolean available =
                !userRepository.existsByNickname(nickname);

        return new NicknameCheckResponse(available);
    }
}