package com.shiori.global.security.jwt;

import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.Instant;
import java.util.Objects;

@Component
public class JwtTokenProvider {

    private static final String TOKEN_TYPE_CLAIM =
            "token_type";
    private static final String ACCESS_TOKEN_TYPE =
            "access";
    private static final String REFRESH_TOKEN_TYPE =
            "refresh";

    private final JwtEncoder jwtEncoder;
    private final JwtProperties properties;

    public JwtTokenProvider(
            JwtEncoder jwtEncoder,
            JwtProperties properties
    ) {
        this.jwtEncoder = jwtEncoder;
        this.properties = properties;
    }

    public String createAccessToken(
            String subject,
            String role
    ) {
        Objects.requireNonNull(
                subject,
                "subject must not be null"
        );
        Objects.requireNonNull(
                role,
                "role must not be null"
        );

        JwtClaimsSet claims = createClaims(
                subject,
                properties.accessTokenExpiration()
        )
                .claim(TOKEN_TYPE_CLAIM, ACCESS_TOKEN_TYPE)
                .claim("role", role)
                .build();

        return encode(claims);
    }

    public String createRefreshToken(String subject) {
        Objects.requireNonNull(
                subject,
                "subject must not be null"
        );

        JwtClaimsSet claims = createClaims(
                subject,
                properties.refreshTokenExpiration()
        )
                .claim(TOKEN_TYPE_CLAIM, REFRESH_TOKEN_TYPE)
                .build();

        return encode(claims);
    }

    private JwtClaimsSet.Builder createClaims(
            String subject,
            Duration expiration
    ) {
        Instant issuedAt = Instant.now();

        return JwtClaimsSet.builder()
                .issuer(properties.issuer())
                .subject(subject)
                .issuedAt(issuedAt)
                .expiresAt(issuedAt.plus(expiration));
    }

    private String encode(JwtClaimsSet claims) {
        JwsHeader header = JwsHeader
                .with(MacAlgorithm.HS256)
                .type("JWT")
                .build();

        return jwtEncoder
                .encode(
                        JwtEncoderParameters.from(
                                header,
                                claims
                        )
                )
                .getTokenValue();
    }
}