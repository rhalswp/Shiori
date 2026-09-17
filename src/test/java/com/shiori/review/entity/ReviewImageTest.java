package com.shiori.review.entity;

import com.shiori.user.entity.Gender;
import com.shiori.user.entity.User;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ReviewImageTest {

    @Test
    void attachesImageToItsOwnersReview() {
        User owner = newUser("owner");
        Review review = Review.draft(owner);
        ReviewImage image = ReviewImage.uploaded(owner, "https://example.com/photo.jpg");

        image.attachTo(review, 0, true);

        assertEquals(review, image.getReview());
        assertEquals(0, image.getDisplayOrder());
        assertTrue(image.isThumbnail());
    }

    @Test
    void rejectsDifferentOwnersEvenBeforeUsersHaveIds() {
        User imageOwner = newUser("image-owner");
        User reviewAuthor = newUser("review-author");
        Review review = Review.draft(reviewAuthor);
        ReviewImage image = ReviewImage.uploaded(imageOwner, "https://example.com/photo.jpg");

        assertThrows(IllegalArgumentException.class, () -> image.attachTo(review, 0, true));

        assertNull(image.getReview());
        assertFalse(image.isThumbnail());
    }

    private User newUser(String name) {
        return User.createLocal(
                name + "@example.com",
                "encoded-password",
                name,
                (short) 2000,
                Gender.NONE,
                5
        );
    }
}
