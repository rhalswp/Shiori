package com.shiori.auth.service;

import com.shiori.auth.dto.request.SignupRequest;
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
import com.shiori.user.entity.Gender;
import com.shiori.user.entity.User;
import com.shiori.user.entity.UserRole;
import com.shiori.user.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SignupServiceTest {

    private static final String EMAIL = "user@example.com";

    @Mock
    private UserRepository userRepository;

    @Mock
    private GenreRepository genreRepository;

    @Mock
    private EmotionRepository emotionRepository;

    @Mock
    private NotificationSettingsRepository
            notificationSettingsRepository;

    @Mock
    private EmailVerificationRepository
            emailVerificationRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private JwtTokenProvider jwtTokenProvider;

    @Mock
    private ApplicationEventPublisher eventPublisher;

    @InjectMocks
    private SignupService signupService;

    @Test
    void signsUpLocalUser() {
        SignupRequest request = createRequest();

        Genre genre = mock(Genre.class);
        Emotion emotion = mock(Emotion.class);
        User savedUser = mock(User.class);

        when(userRepository.existsByEmail(EMAIL))
                .thenReturn(false);
        when(userRepository.existsByNickname("reader"))
                .thenReturn(false);
        when(emailVerificationRepository.isVerified(EMAIL))
                .thenReturn(true);
        when(genreRepository.findAllById(Set.of(1L)))
                .thenReturn(List.of(genre));
        when(emotionRepository.findAllById(Set.of(1L)))
                .thenReturn(List.of(emotion));
        when(genre.getCode()).thenReturn((short) 1);
        when(passwordEncoder.encode("Password1!"))
                .thenReturn("encoded-password");
        when(userRepository.saveAndFlush(any(User.class)))
                .thenReturn(savedUser);
        when(savedUser.getId()).thenReturn(42L);
        when(savedUser.getNickname()).thenReturn("reader");
        when(savedUser.getRole()).thenReturn(UserRole.USER);
        when(jwtTokenProvider.createAccessToken("42", "USER"))
                .thenReturn("access-token");

        SignupResponse response =
                signupService.signup(request);

        ArgumentCaptor<User> userCaptor =
                ArgumentCaptor.forClass(User.class);

        verify(userRepository).saveAndFlush(userCaptor.capture());

        User userToSave = userCaptor.getValue();

        ArgumentCaptor<SignupCompletedEvent> eventCaptor =
                ArgumentCaptor.forClass(
                        SignupCompletedEvent.class
                );

        verify(eventPublisher)
                .publishEvent(eventCaptor.capture());

        assertAll(
                () -> assertEquals(42L, response.userId()),
                () -> assertEquals(
                        "reader",
                        response.nickname()
                ),
                () -> assertEquals(
                        "access-token",
                        response.accessToken()
                ),
                () -> assertEquals(
                        "encoded-password",
                        userToSave.getPassword()
                ),
                () -> assertEquals(
                        1,
                        userToSave.getGenres().size()
                ),
                () -> assertEquals(
                        1,
                        userToSave.getEmotions().size()
                ),
                () -> assertEquals(
                        EMAIL,
                        eventCaptor.getValue().email()
                )
        );

        verify(notificationSettingsRepository)
                .save(any(NotificationSettings.class));
    }

    @Test
    void rejectsSignupWhenEmailIsNotVerified() {
        SignupRequest request = createRequest();

        when(userRepository.existsByEmail(EMAIL))
                .thenReturn(false);
        when(emailVerificationRepository.isVerified(EMAIL))
                .thenReturn(false);

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> signupService.signup(request)
        );

        assertAll(
                () -> assertEquals(
                        ErrorCode.EMAIL_NOT_VERIFIED,
                        exception.getErrorCode()
                ),
                () -> assertEquals(
                        "이메일 인증을 완료해 주세요.",
                        exception.getFields().get("email")
                )
        );

        verify(userRepository, never())
                .save(any(User.class));

        verifyNoInteractions(
                genreRepository,
                emotionRepository,
                passwordEncoder,
                jwtTokenProvider,
                notificationSettingsRepository,
                eventPublisher
        );
    }

    private SignupRequest createRequest() {
        return new SignupRequest(
                EMAIL,
                "Password1!",
                "reader",
                2000,
                Gender.NONE,
                Set.of(1L),
                Set.of(1L),
                5
        );
    }
}