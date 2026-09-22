package com.shiori.auth.support;

import com.shiori.global.security.jwt.JwtProperties;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseCookie;
import org.springframework.stereotype.Component;

import java.time.Duration;

@Component
public class RefreshTokenCookieFactory {

    public static final String COOKIE_NAME =
            "refreshToken";

    private final JwtProperties jwtProperties;
    private final boolean secure;

    public RefreshTokenCookieFactory(
            JwtProperties jwtProperties,
            @Value("${shiori.auth.refresh-cookie-secure}")
            boolean secure
    ) {
        this.jwtProperties = jwtProperties;
        this.secure = secure;
    }

    public ResponseCookie create(String refreshToken) {
        return ResponseCookie
                .from(COOKIE_NAME, refreshToken)
                .httpOnly(true)
                .secure(secure)
                .sameSite("Lax")
                .path("/api/v1/auth")
                .maxAge(
                        jwtProperties
                                .refreshTokenExpiration()
                )
                .build();
    }

    public ResponseCookie delete() {
        return ResponseCookie
                .from(COOKIE_NAME, "")
                .httpOnly(true)
                .secure(secure)
                .sameSite("Lax")
                .path("/api/v1/auth")
                .maxAge(Duration.ZERO)
                .build();
    }
}