package com.shiori.ai.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "shiori.gemini.quota")
public record GeminiQuotaProperties(
        int requestsPerMinute,
        int requestsPerDay
) {
}