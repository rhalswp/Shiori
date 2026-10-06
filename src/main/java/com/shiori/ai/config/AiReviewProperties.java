package com.shiori.ai.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "shiori.ai-review")
public record AiReviewProperties(
        boolean enabled,
        Long accountId,
        String apiKey,
        String model,
        int requestsPerMinute,
        int maxBooks,
        int maxRetries
) {
}
