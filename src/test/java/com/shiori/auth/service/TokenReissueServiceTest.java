package com.shiori.auth.service;

import com.shiori.auth.dto.response.TokenReissueResponse;
import com.shiori.auth.repository.RefreshTokenRepository;
import com.shiori.global.exception.BusinessException;
import com.shiori.global.exception.ErrorCode;
import com.shiori.global.security.jwt.JwtTokenProvider;
import com.shiori.user.entity.User;
import com.shiori.user.entity.UserRole;
import com.shiori.user.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TokenReissueServiceTest {

    @Mock
    private JwtDecoder refreshTokenDecoder;

    @Mock
    private RefreshTokenRepository refreshTokenRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private JwtTokenProvider jwtTokenProvider;

    @Mock
    private Jwt jwt;

    @Mock
    private User user;

    private TokenReissueService tokenReissueService;

    @BeforeEach
    void setUp() {
        tokenReissueService = new TokenReissueService(
                refreshTokenDecoder,
                refreshTokenRepository,
                userRepository,
                jwtTokenProvider
        );
    }

    @Test
    void returnsNewAccessTokenWhenRefreshTokenMatches() {
        when(refreshTokenDecoder.decode("refresh-token"))
                .thenReturn(jwt);
        when(jwt.getSubject()).thenReturn("12");

        when(refreshTokenRepository.findByUserId(12L))
                .thenReturn(
                        Optional.of("refresh-token")
                );

        when(userRepository
                .findByIdAndDeletedAtIsNull(12L))
                .thenReturn(Optional.of(user));

        when(user.getId()).thenReturn(12L);
        when(user.getRole()).thenReturn(UserRole.USER);

        when(jwtTokenProvider.createAccessToken(
                "12",
                "USER"
        )).thenReturn("new-access-token");

        TokenReissueResponse response =
                tokenReissueService.reissue(
                        "refresh-token"
                );

        assertThat(response.accessToken())
                .isEqualTo("new-access-token");
    }

    @Test
    void deletesStoredTokenWhenRefreshTokenDoesNotMatch() {
        when(refreshTokenDecoder.decode("request-token"))
                .thenReturn(jwt);
        when(jwt.getSubject()).thenReturn("12");

        when(refreshTokenRepository.findByUserId(12L))
                .thenReturn(
                        Optional.of("stored-token")
                );

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> tokenReissueService.reissue(
                        "request-token"
                )
        );

        assertThat(exception.getErrorCode())
                .isEqualTo(ErrorCode.UNAUTHORIZED);

        verify(refreshTokenRepository)
                .deleteByUserId(12L);

        verifyNoInteractions(
                userRepository,
                jwtTokenProvider
        );
    }

    @Test
    void rejectsRefreshTokenAfterPasswordChangeRevokesStoredToken() {
        when(refreshTokenDecoder.decode("old-refresh-token"))
                .thenReturn(jwt);

        when(jwt.getSubject())
                .thenReturn("12");

        when(refreshTokenRepository.findByUserId(12L))
                .thenReturn(Optional.empty());

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> tokenReissueService.reissue(
                        "old-refresh-token"
                )
        );

        assertThat(exception.getErrorCode())
                .isEqualTo(ErrorCode.UNAUTHORIZED);

        verifyNoInteractions(
                userRepository,
                jwtTokenProvider
        );
    }

    @Test
    void rejectsMissingRefreshToken() {
        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> tokenReissueService.reissue(null)
        );

        assertThat(exception.getErrorCode())
                .isEqualTo(ErrorCode.UNAUTHORIZED);

        verifyNoInteractions(
                refreshTokenDecoder,
                refreshTokenRepository,
                userRepository,
                jwtTokenProvider
        );
    }

    @Test
    void rejectsAiAccountAndDeletesStoredRefreshToken() {
        when(refreshTokenDecoder.decode("refresh-token"))
                .thenReturn(jwt);
        when(jwt.getSubject()).thenReturn("12");

        when(refreshTokenRepository.findByUserId(12L))
                .thenReturn(Optional.of("refresh-token"));

        when(userRepository
                .findByIdAndDeletedAtIsNull(12L))
                .thenReturn(Optional.of(user));

        when(user.getRole()).thenReturn(UserRole.AI);

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> tokenReissueService.reissue(
                        "refresh-token"
                )
        );

        assertThat(exception.getErrorCode())
                .isEqualTo(ErrorCode.UNAUTHORIZED);

        verify(refreshTokenRepository)
                .deleteByUserId(12L);

        verifyNoInteractions(jwtTokenProvider);
    }
}