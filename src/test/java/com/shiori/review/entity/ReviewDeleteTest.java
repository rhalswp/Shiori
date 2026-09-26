package com.shiori.review.entity;

import com.shiori.user.entity.User;
import org.junit.jupiter.api.Test;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;

class ReviewDeleteTest {

    @Test
    void deletesReview() {
        User user = mock(User.class);
        Review review = Review.draft(user);

        OffsetDateTime deletedAt = OffsetDateTime.of(
                2026,
                9,
                25,
                12,
                0,
                0,
                0,
                ZoneOffset.UTC
        );

        review.delete(deletedAt);

        assertEquals(
                deletedAt,
                review.getDeletedAt()
        );
    }

    @Test
    void rejectsRepeatedDelete() {
        User user = mock(User.class);
        Review review = Review.draft(user);

        OffsetDateTime first = OffsetDateTime.of(
                2026,
                9,
                25,
                12,
                0,
                0,
                0,
                ZoneOffset.UTC
        );

        OffsetDateTime second = first.plusMinutes(1);

        review.delete(first);

        assertThrows(
                IllegalStateException.class,
                () -> review.delete(second)
        );

        assertEquals(
                first,
                review.getDeletedAt()
        );
    }

    @Test
    void requiresDeleteTime() {
        User user = mock(User.class);
        Review review = Review.draft(user);

        assertThrows(
                NullPointerException.class,
                () -> review.delete(null)
        );
    }
}