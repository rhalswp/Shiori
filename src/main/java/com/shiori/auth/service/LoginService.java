package com.shiori.auth.service;

import com.shiori.auth.dto.request.LoginRequest;
import com.shiori.auth.dto.response.LoginResponse;
import com.shiori.auth.repository.RefreshTokenRepository;
import com.shiori.global.exception.BusinessException;
import com.shiori.global.exception.ErrorCode;
import com.shiori.global.security.jwt.JwtProperties;
import com.shiori.global.security.jwt.JwtTokenProvider;
import com.shiori.user.entity.AuthProvider;
import com.shiori.user.entity.User;
import com.shiori.user.entity.UserRole;
import com.shiori.user.repository.UserRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;

@Service
@Transactional(readOnly = true)
public class LoginService {

    private final UserRepository userRepository;
    private final RefreshTokenRepository
            refreshTokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenProvider jwtTokenProvider;
    private final JwtProperties jwtProperties;

    public LoginService(
            UserRepository userRepository,
            RefreshTokenRepository refreshTokenRepository,
            PasswordEncoder passwordEncoder,
            JwtTokenProvider jwtTokenProvider,
            JwtProperties jwtProperties
    ) {
        this.userRepository = userRepository;
        this.refreshTokenRepository =
                refreshTokenRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtTokenProvider = jwtTokenProvider;
        this.jwtProperties = jwtProperties;
    }

    public LoginResult login(LoginRequest request) {
        String email = request.email()
                .toLowerCase(Locale.ROOT);

        User user = userRepository
                .findByEmailAndDeletedAtIsNull(email)
                .orElseThrow(
                        () -> new BusinessException(
                                ErrorCode.LOGIN_FAILED
                        )
                );

        if (user.getRole() == UserRole.AI) {
            throw new BusinessException(
                    ErrorCode.LOGIN_FAILED
            );
        }

        if (user.getProvider() != AuthProvider.LOCAL) {
            throw new BusinessException(
                    ErrorCode.SOCIAL_ACCOUNT_ONLY
            );
        }

        if (!passwordEncoder.matches(
                request.password(),
                user.getPassword()
        )) {
            throw new BusinessException(
                    ErrorCode.LOGIN_FAILED
            );
        }

        String subject = user.getId().toString();

        String accessToken =
                jwtTokenProvider.createAccessToken(
                        subject,
                        user.getRole().name()
                );

        String refreshToken =
                jwtTokenProvider.createRefreshToken(
                        subject
                );

        refreshTokenRepository.save(
                user.getId(),
                refreshToken,
                jwtProperties.refreshTokenExpiration()
        );

        LoginResponse response = new LoginResponse(
                accessToken,
                new LoginResponse.UserInfo(
                        user.getId(),
                        user.getNickname(),
                        user.getProfileImageUrl()
                )
        );

        return new LoginResult(
                response,
                refreshToken
        );
    }
}