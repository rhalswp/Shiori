package com.shiori.global.security.jwt;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Base64;
import java.util.Collection;

import static org.assertj.core.api.Assertions.assertThat;
import org.springframework.security.oauth2.jwt.JwtValidationException;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

class JwtTokenProviderTest {

    private JwtTokenProvider tokenProvider;
    private JwtDecoder jwtDecoder;
    private JwtProperties properties;
    private JwtDecoder refreshTokenDecoder;

    @BeforeEach
    void setUp() {
        String secret = Base64.getEncoder().encodeToString(
                "01234567890123456789012345678901"
                        .getBytes(StandardCharsets.UTF_8)
        );

        properties = new JwtProperties(
                secret,
                "shiori-test",
                Duration.ofMinutes(30),
                Duration.ofDays(14)
        );

        JwtConfig jwtConfig = new JwtConfig();
        SecretKey secretKey = jwtConfig.jwtSecretKey(properties);
        JwtEncoder jwtEncoder = jwtConfig.jwtEncoder(secretKey);

        jwtDecoder = jwtConfig.jwtDecoder(secretKey, properties);
        refreshTokenDecoder =
                jwtConfig.refreshTokenDecoder(
                        secretKey,
                        properties
                );
        tokenProvider = new JwtTokenProvider(jwtEncoder, properties);
    }

    @Test
    void createsAccessTokenWithExpectedClaims() {
        String token = tokenProvider.createAccessToken("1", "USER");

        Jwt jwt = jwtDecoder.decode(token);

        assertThat(jwt.getSubject()).isEqualTo("1");
        assertThat(jwt.getClaimAsString("iss"))
                .isEqualTo("shiori-test");
        assertThat(jwt.getClaimAsString("role"))
                .isEqualTo("USER");
        assertThat(jwt.getExpiresAt())
                .isEqualTo(
                        jwt.getIssuedAt()
                                .plus(properties.accessTokenExpiration())
                );
        assertThat(jwt.getClaimAsString("token_type"))
                .isEqualTo("access");
    }

    @Test
    void convertsRoleClaimToSpringAuthority() {
        String token = tokenProvider.createAccessToken("1", "USER");
        Jwt jwt = jwtDecoder.decode(token);

        JwtRoleConverter converter = new JwtRoleConverter();
        Collection<GrantedAuthority> authorities =
                converter.convert(jwt);

        assertThat(authorities)
                .extracting(GrantedAuthority::getAuthority)
                .containsExactly("ROLE_USER");
    }

    @Test
    void rejectsRefreshTokenAsAccessToken() {
        String refreshToken =
                tokenProvider.createRefreshToken("1");

        assertThatThrownBy(
                () -> jwtDecoder.decode(refreshToken)
        ).isInstanceOf(JwtValidationException.class);
    }

    @Test
    void validatesRefreshTokenWithRefreshTokenDecoder() {
        String refreshToken =
                tokenProvider.createRefreshToken("1");

        Jwt jwt = refreshTokenDecoder.decode(refreshToken);

        assertThat(jwt.getSubject()).isEqualTo("1");
        assertThat(jwt.getClaimAsString("token_type"))
                .isEqualTo("refresh");
        assertThat(jwt.getExpiresAt())
                .isEqualTo(
                        jwt.getIssuedAt()
                                .plus(
                                        properties
                                                .refreshTokenExpiration()
                                )
                );
    }

    @Test
    void rejectsAccessTokenAsRefreshToken() {
        String accessToken =
                tokenProvider.createAccessToken(
                        "1",
                        "USER"
                );

        assertThatThrownBy(
                () -> refreshTokenDecoder.decode(accessToken)
        ).isInstanceOf(JwtValidationException.class);
    }
}