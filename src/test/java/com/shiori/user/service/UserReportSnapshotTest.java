package com.shiori.user.service;

import org.junit.jupiter.api.Test;

import java.util.List;

import static com.shiori.user.support.UserReportFixtures.*;
import static org.assertj.core.api.Assertions.assertThat;

class UserReportSnapshotTest {

    @Test
    void countsNewReviewsEvenWhenOldReviewsWereDeleted() {
        assertThat(snapshot().countNewReviews(List.of(4L, 5L, 6L, 7L, 8L))).isEqualTo(3);
    }

    @Test
    void doesNotCountExistingReviewsAgain() {
        assertThat(snapshot().countNewReviews(List.of(1L, 2L, 3L, 4L, 5L))).isZero();
    }

    @Test
    void addsSummaryWithoutChangingStatisticsOrCacheDates() {
        var original = report();
        var completed = original.withComment("문학 리뷰를 많이 작성하셨어요.");
        assertThat(completed.pages()).startsWith("AI_SUMMARY");
        assertThat(completed.generatedAt()).isEqualTo(original.generatedAt());
        assertThat(completed.expiresAt()).isEqualTo(original.expiresAt());
        assertThat(completed.favoriteGenres()).isEqualTo(original.favoriteGenres());
    }
}
