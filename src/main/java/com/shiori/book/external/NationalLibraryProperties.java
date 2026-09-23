package com.shiori.book.external;

import org.springframework.boot.context.properties.ConfigurationProperties;

/** 국립중앙도서관 ISBN 서지정보 API 연결 설정이다. */
@ConfigurationProperties(prefix = "shiori.national-library")
public record NationalLibraryProperties(
        String baseUrl,
        String apiKey
) {
}