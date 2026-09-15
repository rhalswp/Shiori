package com.shiori.global.security.jwt;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import java.time.Duration;

@Validated
@ConfigurationProperties(prefix = "shiori.jwt")
public record JwtProperties(
        @NotBlank
        String secretBase64,

        @NotBlank
        String issuer,

        @NotNull
        Duration accessTokenExpiration,

        @NotNull
        Duration refreshTokenExpiration
) {
}