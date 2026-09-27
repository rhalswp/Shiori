package com.shiori.main.dto.response;

import java.time.OffsetDateTime;

public record PopularReviewResponse(
        Long id,
        String title,
        String thumbnailUrl,
        Short rating,
        BookSummary book,
        AuthorSummary author,
        int likeCount,
        int commentCount,
        int bookmarkCount,
        OffsetDateTime publishedAt
) {
    public record BookSummary(
            Long id,
            String title,
            String author
    ) {
    }

    public record AuthorSummary(
            Long id,
            String nickname,
            String profileImageUrl
    ) {
    }
}