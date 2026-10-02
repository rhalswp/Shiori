package com.shiori.review.repository;

import com.shiori.review.dto.request.ReviewCursor;
import com.shiori.review.dto.request.ReviewExploreSort;

import java.time.OffsetDateTime;

public record ReviewExploreRow(
        Long reviewId,
        OffsetDateTime publishedAt,
        int likeCount,
        int viewCount
) {

    public ReviewCursor toCursor(ReviewExploreSort sort) {
        String value = switch (sort) {
            case LATEST -> publishedAt.toString();
            case POPULAR -> Integer.toString(likeCount);
            case VIEW -> Integer.toString(viewCount);
        };

        return ReviewCursor.of(sort, value, reviewId);
    }
}