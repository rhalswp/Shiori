package com.shiori.review.dto.response;

import java.time.OffsetDateTime;

public record UserReviewSummaryResponse(
        Long id,
        String title,
        String thumbnailUrl,
        String summary,
        Short rating,
        BookInfo book,
        int likeCount,
        int commentCount,
        int bookmarkCount,
        boolean isLiked,
        boolean isBookmarked,
        OffsetDateTime publishedAt
) {

    public record BookInfo(
            Long id,
            String title,
            String author
    ) {
    }
}