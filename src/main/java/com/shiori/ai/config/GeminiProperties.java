package com.shiori.ai.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "shiori.gemini")
public record GeminiProperties(
        boolean enabled,
        String apiKey,
        String model
) {
}