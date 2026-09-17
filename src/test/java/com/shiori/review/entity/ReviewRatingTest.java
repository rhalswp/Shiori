package com.shiori.review.entity;

import com.shiori.user.entity.Gender;
import com.shiori.user.entity.User;
import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ReviewRatingTest {

    @Test
    void acceptsBoundaryRatingsAndAllowsOmissionInDraft() {
        Review review = newDraft();

        writeRating(review, (short) 1);
        assertEquals((short) 1, review.getRating());

        writeRating(review, (short) 10);
        assertEquals((short) 10, review.getRating());

        writeRating(review, null);
        assertNull(review.getRating());
    }

    @Test
    void rejectsOutOfRangeRatingWithoutChangingDraft() {
        Review review = newDraft();
        writeRating(review, (short) 7);

        assertThrows(IllegalArgumentException.class, () -> writeRating(review, (short) 0));
        assertEquals((short) 7, review.getRating());

        assertThrows(IllegalArgumentException.class, () -> writeRating(review, (short) 11));
        assertEquals((short) 7, review.getRating());
    }

    private Review newDraft() {
        User user = User.createLocal(
                "rating@example.com",
                "encoded-password",
                "rating-user",
                (short) 2000,
                Gender.NONE,
                5
        );
        return Review.draft(user);
    }

    private void writeRating(Review review, Short rating) {
        review.writeDraft(null, "임시 제목", "임시 내용", rating, Set.of(), Set.of(), null);
    }
}
