package com.shiori.main.dto.response;

public record RecommendedBookResponse(
        Long id,
        String title,
        String author,
        String thumbnailUrl
) {
}