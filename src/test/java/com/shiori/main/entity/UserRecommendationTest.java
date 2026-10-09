package com.shiori.main.entity;

import com.shiori.book.entity.Book;
import com.shiori.user.entity.User;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;

class UserRecommendationTest {

    private static final String DEFAULT_REASON =
            "회원님 취향에 맞는 도서예요.";

    @Test
    void createsRecommendationWithDefaultReasonAndSevenDayExpiry() {
        OffsetDateTime generatedAt =
                OffsetDateTime.parse("2026-10-07T10:00:00+09:00");

        UserRecommendation recommendation = createRecommendation(generatedAt);

        assertEquals(DEFAULT_REASON, recommendation.getReason());
        assertEquals(generatedAt, recommendation.getGeneratedAt());
        assertEquals(generatedAt.plusDays(7), recommendation.getExpiresAt());
    }

    @Test
    void updatesReasonWithoutChangingExpiry() {
        OffsetDateTime generatedAt =
                OffsetDateTime.parse("2026-10-07T10:00:00+09:00");
        UserRecommendation recommendation = createRecommendation(generatedAt);

        recommendation.updateReason("  선호하는 감정과 어울리는 도서예요.  ");

        assertEquals(
                "선호하는 감정과 어울리는 도서예요.",
                recommendation.getReason()
        );
        assertEquals(generatedAt.plusDays(7), recommendation.getExpiresAt());
    }

    @Test
    void usesDefaultReasonForNullOrBlankInput() {
        UserRecommendation recommendation = createRecommendation(
                OffsetDateTime.parse("2026-10-07T10:00:00+09:00")
        );

        recommendation.updateReason("생성된 문구");
        recommendation.updateReason(null);
        assertEquals(DEFAULT_REASON, recommendation.getReason());

        recommendation.updateReason("생성된 문구");
        recommendation.updateReason(" \n\t ");
        assertEquals(DEFAULT_REASON, recommendation.getReason());
    }

    @Test
    void acceptsTwoHundredCharacters() {
        UserRecommendation recommendation = createRecommendation(
                OffsetDateTime.parse("2026-10-07T10:00:00+09:00")
        );
        String reason = "가".repeat(200);

        recommendation.updateReason(reason);

        assertEquals(reason, recommendation.getReason());
    }

    @Test
    void rejectsLongReasonWithoutChangingPreviousValue() {
        UserRecommendation recommendation = createRecommendation(
                OffsetDateTime.parse("2026-10-07T10:00:00+09:00")
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> recommendation.updateReason("가".repeat(201))
        );

        assertEquals(DEFAULT_REASON, recommendation.getReason());
    }

    private UserRecommendation createRecommendation(
            OffsetDateTime generatedAt
    ) {
        return UserRecommendation.create(
                mock(User.class),
                mock(Book.class),
                new BigDecimal("0.7500"),
                RecommendationStrategy.PREFERENCE,
                generatedAt
        );
    }
}