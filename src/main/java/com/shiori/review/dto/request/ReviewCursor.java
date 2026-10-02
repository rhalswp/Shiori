package com.shiori.review.dto.request;

public record ReviewCursor(
        int version,
        ReviewExploreSort sort,
        String value,
        Long reviewId
) {

    public static final int CURRENT_VERSION = 1;

    public static ReviewCursor of(
            ReviewExploreSort sort,
            String value,
            Long reviewId
    ) {
        return new ReviewCursor(
                CURRENT_VERSION,
                sort,
                value,
                reviewId
        );
    }
}