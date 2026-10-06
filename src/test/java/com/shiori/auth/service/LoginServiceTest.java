package com.shiori.auth.service;

import com.shiori.auth.dto.request.LoginRequest;
import com.shiori.auth.repository.RefreshTokenRepository;
import com.shiori.global.exception.BusinessException;
import com.shiori.global.exception.ErrorCode;
import com.shiori.global.security.jwt.JwtProperties;
import com.shiori.global.security.jwt.JwtTokenProvider;
import com.shiori.user.entity.AuthProvider;
import com.shiori.user.entity.User;
import com.shiori.user.entity.UserRole;
import com.shiori.user.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.Duration;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.verifyNoInteractions;

@ExtendWith(MockitoExtension.class)
class LoginServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private RefreshTokenRepository
            refreshTokenRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private JwtTokenProvider jwtTokenProvider;

    @Mock
    private User user;

    private JwtProperties jwtProperties;
    private LoginService loginService;

    @BeforeEach
    void setUp() {
        jwtProperties = new JwtProperties(
                "test-secret",
                "shiori-test",
                Duration.ofMinutes(30),
                Duration.ofDays(14)
        );

        loginService = new LoginService(
                userRepository,
                refreshTokenRepository,
                passwordEncoder,
                jwtTokenProvider,
                jwtProperties
        );
    }

    @Test
    void returnsTokensAndUserWhenCredentialsMatch() {
        LoginRequest request = new LoginRequest(
                "USER@EXAMPLE.COM",
                "Password1!"
        );

        when(userRepository
                .findByEmailAndDeletedAtIsNull(
                        "user@example.com"
                ))
                .thenReturn(Optional.of(user));

        when(user.getProvider())
                .thenReturn(AuthProvider.LOCAL);
        when(user.getPassword())
                .thenReturn("encoded-password");
        when(user.getId())
                .thenReturn(12L);
        when(user.getRole())
                .thenReturn(UserRole.USER);
        when(user.getNickname())
                .thenReturn("reader");
        when(user.getProfileImageUrl())
                .thenReturn(null);

        when(passwordEncoder.matches(
                "Password1!",
                "encoded-password"
        )).thenReturn(true);

        when(jwtTokenProvider.createAccessToken(
                "12",
                "USER"
        )).thenReturn("access-token");

        when(jwtTokenProvider.createRefreshToken("12"))
                .thenReturn("refresh-token");

        LoginResult result = loginService.login(request);

        assertThat(result.refreshToken())
                .isEqualTo("refresh-token");
        assertThat(result.response().accessToken())
                .isEqualTo("access-token");
        assertThat(result.response().user().id())
                .isEqualTo(12L);
        assertThat(result.response().user().nickname())
                .isEqualTo("reader");
        assertThat(
                result.response()
                        .user()
                        .profileImageUrl()
        ).isNull();

        verify(refreshTokenRepository).save(
                12L,
                "refresh-token",
                Duration.ofDays(14)
        );
    }

    @Test
    void returnsLoginFailedWhenEmailDoesNotExist() {
        LoginRequest request = new LoginRequest(
                "missing@example.com",
                "Password1!"
        );

        when(userRepository
                .findByEmailAndDeletedAtIsNull(
                        "missing@example.com"
                ))
                .thenReturn(Optional.empty());

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> loginService.login(request)
        );

        assertThat(exception.getErrorCode())
                .isEqualTo(ErrorCode.LOGIN_FAILED);
    }

    @Test
    void returnsLoginFailedWhenPasswordDoesNotMatch() {
        LoginRequest request = new LoginRequest(
                "user@example.com",
                "WrongPassword1!"
        );

        when(userRepository
                .findByEmailAndDeletedAtIsNull(
                        "user@example.com"
                ))
                .thenReturn(Optional.of(user));

        when(user.getProvider())
                .thenReturn(AuthProvider.LOCAL);
        when(user.getPassword())
                .thenReturn("encoded-password");

        when(passwordEncoder.matches(
                "WrongPassword1!",
                "encoded-password"
        )).thenReturn(false);

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> loginService.login(request)
        );

        assertThat(exception.getErrorCode())
                .isEqualTo(ErrorCode.LOGIN_FAILED);
    }

    @Test
    void rejectsAiAccountBeforeCheckingPassword() {
        LoginRequest request = new LoginRequest(
                "ai@example.com",
                "Password1!"
        );

        when(userRepository
                .findByEmailAndDeletedAtIsNull(
                        "ai@example.com"
                ))
                .thenReturn(Optional.of(user));

        when(user.getRole()).thenReturn(UserRole.AI);

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> loginService.login(request)
        );

        assertThat(exception.getErrorCode())
                .isEqualTo(ErrorCode.LOGIN_FAILED);

        verifyNoInteractions(
                passwordEncoder,
                jwtTokenProvider,
                refreshTokenRepository
        );
    }
}
