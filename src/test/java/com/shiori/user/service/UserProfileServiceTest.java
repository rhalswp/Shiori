package com.shiori.user.service;

import com.shiori.auth.dto.response.NicknameCheckResponse;
import com.shiori.auth.service.LogoutService;
import com.shiori.emotion.entity.Emotion;
import com.shiori.genre.entity.Genre;
import com.shiori.emotion.repository.EmotionRepository;
import com.shiori.genre.repository.GenreRepository;
import com.shiori.global.exception.BusinessException;
import com.shiori.global.exception.ErrorCode;
import com.shiori.user.dto.request.UpdateMyProfileRequest;
import com.shiori.user.dto.request.UpdatePasswordRequest;
import com.shiori.user.entity.Gender;
import com.shiori.user.entity.User;
import com.shiori.user.event.UserPreferencesChangedEvent;
import com.shiori.user.repository.PasswordChangeAttemptRepository;
import com.shiori.user.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.ArgumentMatchers.any;

@ExtendWith(MockitoExtension.class)
class UserProfileServiceTest {

    private static final Long USER_ID = Long.valueOf(1);
    private static final String CLIENT_IP = "127.0.0.1";

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private LogoutService logoutService;

    @Mock
    private PasswordChangeAttemptRepository
            passwordChangeAttemptRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private GenreRepository genreRepository;

    @Mock
    private EmotionRepository emotionRepository;

    @Mock
    private ApplicationEventPublisher eventPublisher;

    @InjectMocks
    private UserProfileService userProfileService;

    private User user;

    @BeforeEach
    void setUp() {
        user = User.createLocal(
                "user@example.com",
                "encoded-password",
                "reader",
                (short) 2000,
                Gender.NONE,
                10
        );

        when(userRepository.findByIdAndDeletedAtIsNull(USER_ID))
                .thenReturn(Optional.of(user));


    }

    @Test
    void currentNicknameIsAvailable() {
        NicknameCheckResponse response =
                userProfileService.checkNickname(
                        USER_ID,
                        "reader"
                );

        assertTrue(response.available());
        assertEquals("사용 가능합니다.", response.message());

        verify(userRepository)
                .findByIdAndDeletedAtIsNull(USER_ID);
    }

    @Test
    void newNicknameIsAvailableWhenNotUsed() {
        when(userRepository.existsByNicknameAndIdNot(
                "newReader",
                USER_ID
        )).thenReturn(false);

        NicknameCheckResponse response =
                userProfileService.checkNickname(
                        USER_ID,
                        "newReader"
                );

        assertTrue(response.available());
        assertEquals("사용 가능합니다.", response.message());

        verify(userRepository)
                .existsByNicknameAndIdNot(
                        "newReader",
                        USER_ID
                );
    }

    @Test
    void newNicknameIsUnavailableWhenAlreadyUsed() {
        when(userRepository.existsByNicknameAndIdNot(
                "alreadyUsed",
                USER_ID
        )).thenReturn(true);

        NicknameCheckResponse response =
                userProfileService.checkNickname(
                        USER_ID,
                        "alreadyUsed"
                );

        assertFalse(response.available());
        assertEquals("중복되는 닉네임입니다.", response.message());

        verify(userRepository)
                .existsByNicknameAndIdNot(
                        "alreadyUsed",
                        USER_ID
                );
    }

    @Test
    void updatesProfileFields() {
        UpdateMyProfileRequest request =
                new UpdateMyProfileRequest(
                        "newReader",
                        "책을 좋아하는 사람",
                        20,
                        null,
                        null
                );

        userProfileService.updateMyProfile(
                USER_ID,
                request
        );

        assertEquals("newReader", user.getNickname());
        assertEquals("책을 좋아하는 사람", user.getBio());
        assertEquals(20, user.getMonthlyGoal());
    }

    @Test
    void doesNotRequestRecommendationRefreshForProfileOnlyChange() {
        userProfileService.updateMyProfile(USER_ID,
                new UpdateMyProfileRequest(null, "소개 변경", null, null, null));

        verify(eventPublisher, never())
                .publishEvent(any(UserPreferencesChangedEvent.class));
    }

    @Test
    void requestsRecommendationRefreshWhenGenresChange() {
        Genre genre = mock(Genre.class);
        when(genre.getId()).thenReturn(2L);
        when(genreRepository.findAllById(Set.of(2L)))
                .thenReturn(List.of(genre));

        userProfileService.updateMyProfile(USER_ID,
                new UpdateMyProfileRequest(null, null, null, Set.of(2L), null));

        verify(eventPublisher).publishEvent(new UserPreferencesChangedEvent(USER_ID));
    }

    @Test
    void requestsRecommendationRefreshWhenEmotionsChange() {
        Emotion emotion = mock(Emotion.class);
        when(emotion.getId()).thenReturn(3L);
        when(emotionRepository.findAllById(Set.of(3L)))
                .thenReturn(List.of(emotion));

        userProfileService.updateMyProfile(USER_ID,
                new UpdateMyProfileRequest(null, null, null, null, Set.of(3L)));

        verify(eventPublisher).publishEvent(new UserPreferencesChangedEvent(USER_ID));
    }

    @Test
    void doesNotRequestRecommendationRefreshForUnchangedPreferences() {
        Genre genre = mock(Genre.class);
        Emotion emotion = mock(Emotion.class);
        when(genre.getId()).thenReturn(2L);
        when(emotion.getId()).thenReturn(3L);
        user.selectGenres(Set.of(genre));
        user.selectEmotions(Set.of(emotion));
        when(genreRepository.findAllById(Set.of(2L)))
                .thenReturn(List.of(genre));
        when(emotionRepository.findAllById(Set.of(3L)))
                .thenReturn(List.of(emotion));

        userProfileService.updateMyProfile(USER_ID,
                new UpdateMyProfileRequest(null, null, null, Set.of(2L), Set.of(3L)));

        verify(eventPublisher, never())
                .publishEvent(any(UserPreferencesChangedEvent.class));
    }

    @Test
    void rejectsBlankNicknameWhenUpdatingProfile() {
        UpdateMyProfileRequest request =
                new UpdateMyProfileRequest(
                        "   ",
                        null,
                        null,
                        null,
                        null
                );

        BusinessException exception =
                assertThrows(
                        BusinessException.class,
                        () -> userProfileService.updateMyProfile(
                                USER_ID,
                                request
                        )
                );

        assertEquals(
                ErrorCode.INVALID_INPUT,
                exception.getErrorCode()
        );
    }

    @Test
    void rejectsDuplicateNicknameWhenUpdatingProfile() {
        when(userRepository.existsByNicknameAndIdNot(
                "alreadyUsed",
                USER_ID
        )).thenReturn(true);

        UpdateMyProfileRequest request =
                new UpdateMyProfileRequest(
                        "alreadyUsed",
                        null,
                        null,
                        null,
                        null
                );

        BusinessException exception =
                assertThrows(
                        BusinessException.class,
                        () -> userProfileService.updateMyProfile(
                                USER_ID,
                                request
                        )
                );

        assertEquals(
                ErrorCode.DUPLICATE_NICKNAME,
                exception.getErrorCode()
        );
    }

    @Test
    void updatesPasswordAfterVerifyingCurrentPassword() {
        when(passwordChangeAttemptRepository.isBlocked(
                USER_ID,
                CLIENT_IP
        )).thenReturn(false);

        when(passwordEncoder.matches(
                "oldPassword!1",
                "encoded-password"
        )).thenReturn(true);

        when(passwordEncoder.encode(
                "newPassword!1"
        )).thenReturn("new-encoded-password");

        UpdatePasswordRequest request =
                new UpdatePasswordRequest(
                        "oldPassword!1",
                        "newPassword!1"
                );

        userProfileService.updatePassword(
                USER_ID,
                request,
                CLIENT_IP
        );

        assertEquals(
                "new-encoded-password",
                user.getPassword()
        );

        verify(passwordChangeAttemptRepository)
                .clearUserFailures(USER_ID);

        verify(logoutService)
                .logout(USER_ID);
    }

    @Test
    void rejectsPasswordUpdateWhenCurrentPasswordDoesNotMatch() {
        when(passwordEncoder.matches(
                "wrongPassword!1",
                "encoded-password"
        )).thenReturn(false);

        when(passwordChangeAttemptRepository.recordFailure(
                USER_ID,
                CLIENT_IP
        )).thenReturn(false);

        when(passwordChangeAttemptRepository.isBlocked(
                USER_ID,
                CLIENT_IP
        )).thenReturn(false);

        UpdatePasswordRequest request =
                new UpdatePasswordRequest(
                        "wrongPassword!1",
                        "newPassword!1"
                );

        BusinessException exception =
                assertThrows(
                        BusinessException.class,
                        () -> userProfileService.updatePassword(
                                USER_ID,
                                request,
                                CLIENT_IP
                        )
                );

        assertEquals(
                ErrorCode.PASSWORD_MISMATCH,
                exception.getErrorCode()
        );

        verify(passwordChangeAttemptRepository)
                .recordFailure(
                        USER_ID,
                        CLIENT_IP
                );
    }

    @Test
    void withdrawsUserAndDeletesRefreshToken() {
        userProfileService.withdraw(USER_ID);

        assertNotNull(user.getDeletedAt());

        verify(logoutService)
                .logout(USER_ID);
    }

    @Test
    void rejectsPasswordUpdateWhenAttemptIsBlocked() {
        when(passwordChangeAttemptRepository.isBlocked(
                USER_ID,
                CLIENT_IP
        )).thenReturn(true);

        UpdatePasswordRequest request =
                new UpdatePasswordRequest(
                        "wrongPassword!1",
                        "newPassword!1"
                );

        BusinessException exception =
                assertThrows(
                        BusinessException.class,
                        () -> userProfileService.updatePassword(
                                USER_ID,
                                request,
                                CLIENT_IP
                        )
                );

        assertEquals(
                ErrorCode.TOO_MANY_REQUESTS,
                exception.getErrorCode()
        );

        verifyNoInteractions(passwordEncoder);
    }

    @Test
    void blocksPasswordUpdateWhenFailureLimitIsReached() {
        when(passwordChangeAttemptRepository.isBlocked(
                USER_ID,
                CLIENT_IP
        )).thenReturn(false);

        when(passwordEncoder.matches(
                "wrongPassword!1",
                "encoded-password"
        )).thenReturn(false);

        when(passwordChangeAttemptRepository.recordFailure(
                USER_ID,
                CLIENT_IP
        )).thenReturn(true);

        UpdatePasswordRequest request =
                new UpdatePasswordRequest(
                        "wrongPassword!1",
                        "newPassword!1"
                );

        BusinessException exception =
                assertThrows(
                        BusinessException.class,
                        () -> userProfileService.updatePassword(
                                USER_ID,
                                request,
                                CLIENT_IP
                        )
                );

        assertEquals(
                ErrorCode.TOO_MANY_REQUESTS,
                exception.getErrorCode()
        );

        verify(passwordChangeAttemptRepository)
                .recordFailure(
                        USER_ID,
                        CLIENT_IP
                );
    }
}
