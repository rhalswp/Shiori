package com.shiori.review.repository;

import com.shiori.review.dto.request.ReviewCursor;
import com.shiori.review.dto.request.ReviewExploreSort;
import org.junit.jupiter.api.Test;

import java.time.OffsetDateTime;

import static org.assertj.core.api.Assertions.assertThat;

class ReviewExploreRowTest {

    private final OffsetDateTime publishedAt =
            OffsetDateTime.parse("2026-10-02T10:00:00+09:00");

    private final ReviewExploreRow row = new ReviewExploreRow(
            501L,
            publishedAt,
            34,
            120
    );

    @Test
    void createsLatestCursorUsingPublishedAt() {
        ReviewCursor cursor = row.toCursor(ReviewExploreSort.LATEST);

        assertThat(cursor).isEqualTo(
                ReviewCursor.of(
                        ReviewExploreSort.LATEST,
                        publishedAt.toString(),
                        501L
                )
        );
    }

    @Test
    void createsPopularCursorUsingLikeCount() {
        ReviewCursor cursor = row.toCursor(ReviewExploreSort.POPULAR);

        assertThat(cursor).isEqualTo(
                ReviewCursor.of(
                        ReviewExploreSort.POPULAR,
                        "34",
                        501L
                )
        );
    }

    @Test
    void createsViewCursorUsingViewCount() {
        ReviewCursor cursor = row.toCursor(ReviewExploreSort.VIEW);

        assertThat(cursor).isEqualTo(
                ReviewCursor.of(
                        ReviewExploreSort.VIEW,
                        "120",
                        501L
                )
        );
    }
}