package com.shiori.review.entity;

import com.shiori.user.entity.User;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;

class ReviewRatingTest {

    @Test
    void changesAndClearsRating() {
        Review draft = Review.draft(mock(User.class));

        draft.changeDraftRating((short) 8);
        assertEquals((short) 8, draft.getRating());

        draft.changeDraftRating(null);
        assertNull(draft.getRating());
    }

    @Test
    void rejectsInvalidRating() {
        Review draft = Review.draft(mock(User.class));

        assertThrows(
                IllegalArgumentException.class,
                () -> draft.changeDraftRating((short) 0)
        );
        assertThrows(
                IllegalArgumentException.class,
                () -> draft.changeDraftRating((short) 11)
        );
    }
}