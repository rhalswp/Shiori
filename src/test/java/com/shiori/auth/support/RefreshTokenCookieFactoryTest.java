package com.shiori.auth.support;

import com.shiori.global.security.jwt.JwtProperties;
import org.junit.jupiter.api.Test;
import org.springframework.http.ResponseCookie;

import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;

class RefreshTokenCookieFactoryTest {

    @Test
    void createsHttpOnlyRefreshTokenCookie() {
        JwtProperties jwtProperties =
                new JwtProperties(
                        "test-secret",
                        "shiori-test",
                        Duration.ofMinutes(30),
                        Duration.ofDays(14)
                );

        RefreshTokenCookieFactory factory =
                new RefreshTokenCookieFactory(
                        jwtProperties,
                        false
                );

        ResponseCookie cookie =
                factory.create("refresh-token");

        assertThat(cookie.getName())
                .isEqualTo("refreshToken");
        assertThat(cookie.getValue())
                .isEqualTo("refresh-token");
        assertThat(cookie.isHttpOnly()).isTrue();
        assertThat(cookie.isSecure()).isFalse();
        assertThat(cookie.getSameSite())
                .isEqualTo("Lax");
        assertThat(cookie.getPath())
                .isEqualTo("/api/v1/auth");
        assertThat(cookie.getMaxAge())
                .isEqualTo(Duration.ofDays(14));
    }

    @Test
    void createsExpiredCookieForLogout() {
        JwtProperties jwtProperties =
                new JwtProperties(
                        "test-secret",
                        "shiori-test",
                        Duration.ofMinutes(30),
                        Duration.ofDays(14)
                );

        RefreshTokenCookieFactory factory =
                new RefreshTokenCookieFactory(
                        jwtProperties,
                        false
                );

        ResponseCookie cookie = factory.delete();

        assertThat(cookie.getName())
                .isEqualTo("refreshToken");
        assertThat(cookie.getValue())
                .isEmpty();
        assertThat(cookie.isHttpOnly())
                .isTrue();
        assertThat(cookie.isSecure())
                .isFalse();
        assertThat(cookie.getSameSite())
                .isEqualTo("Lax");
        assertThat(cookie.getPath())
                .isEqualTo("/api/v1/auth");
        assertThat(cookie.getMaxAge())
                .isZero();
    }
}
