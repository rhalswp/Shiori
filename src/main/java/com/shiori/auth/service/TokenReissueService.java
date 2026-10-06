package com.shiori.auth.service;

import com.shiori.auth.dto.response.TokenReissueResponse;
import com.shiori.auth.repository.RefreshTokenRepository;
import com.shiori.global.exception.BusinessException;
import com.shiori.global.exception.ErrorCode;
import com.shiori.global.security.jwt.JwtTokenProvider;
import com.shiori.user.entity.User;
import com.shiori.user.entity.UserRole;
import com.shiori.user.repository.UserRepository;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

@Service
@Transactional(readOnly = true)
public class TokenReissueService {

    private final JwtDecoder refreshTokenDecoder;
    private final RefreshTokenRepository refreshTokenRepository;
    private final UserRepository userRepository;
    private final JwtTokenProvider jwtTokenProvider;

    public TokenReissueService(
            @Qualifier("refreshTokenDecoder")
            JwtDecoder refreshTokenDecoder,
            RefreshTokenRepository refreshTokenRepository,
            UserRepository userRepository,
            JwtTokenProvider jwtTokenProvider
    ) {
        this.refreshTokenDecoder = refreshTokenDecoder;
        this.refreshTokenRepository =
                refreshTokenRepository;
        this.userRepository = userRepository;
        this.jwtTokenProvider = jwtTokenProvider;
    }

    public TokenReissueResponse reissue(
            String refreshToken
    ) {
        Jwt jwt = decode(refreshToken);
        Long userId = parseUserId(jwt);

        String storedToken = refreshTokenRepository
                .findByUserId(userId)
                .orElseThrow(
                        () -> new BusinessException(
                                ErrorCode.UNAUTHORIZED
                        )
                );

        if (!matches(storedToken, refreshToken)) {
            refreshTokenRepository.deleteByUserId(userId);

            throw new BusinessException(
                    ErrorCode.UNAUTHORIZED
            );
        }

        User user = userRepository
                .findByIdAndDeletedAtIsNull(userId)
                .orElseThrow(() -> {
                    refreshTokenRepository
                            .deleteByUserId(userId);

                    return new BusinessException(
                            ErrorCode.UNAUTHORIZED
                    );
                });

        if (user.getRole() == UserRole.AI) {
            refreshTokenRepository.deleteByUserId(userId);

            throw new BusinessException(
                    ErrorCode.UNAUTHORIZED
            );
        }

        String accessToken =
                jwtTokenProvider.createAccessToken(
                        user.getId().toString(),
                        user.getRole().name()
                );

        return new TokenReissueResponse(accessToken);
    }

    private Jwt decode(String refreshToken) {
        if (refreshToken == null
                || refreshToken.isBlank()) {
            throw new BusinessException(
                    ErrorCode.UNAUTHORIZED
            );
        }

        try {
            return refreshTokenDecoder.decode(
                    refreshToken
            );
        } catch (JwtException exception) {
            throw new BusinessException(
                    ErrorCode.UNAUTHORIZED
            );
        }
    }

    private Long parseUserId(Jwt jwt) {
        try {
            return Long.valueOf(jwt.getSubject());
        } catch (NumberFormatException exception) {
            throw new BusinessException(
                    ErrorCode.UNAUTHORIZED
            );
        }
    }

    private boolean matches(
            String storedToken,
            String requestToken
    ) {
        return MessageDigest.isEqual(
                storedToken.getBytes(
                        StandardCharsets.UTF_8
                ),
                requestToken.getBytes(
                        StandardCharsets.UTF_8
                )
        );
    }
}