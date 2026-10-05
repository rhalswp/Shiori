package com.shiori.book.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "shiori.library-naru")
public record LibraryNaruProperties(
        String apiKey
) {
}