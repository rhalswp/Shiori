package com.shiori.main.dto.response;

import java.math.BigDecimal;

public record BestBookResponse(
        Long id,
        String title,
        String author,
        String thumbnailUrl,
        BigDecimal averageRating,
        int ratingCount,
        int reviewCount,
        int wishCount
) {
}