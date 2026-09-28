package com.shiori.review.dto.response;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ReviewBookmarkResponseTest {

    @Test
    void returnsBookmarkState() {
        ReviewBookmarkResponse response =
                new ReviewBookmarkResponse(
                        true,
                        35
                );

        assertTrue(response.isBookmarked());
        assertEquals(35, response.bookmarkCount());
    }
}