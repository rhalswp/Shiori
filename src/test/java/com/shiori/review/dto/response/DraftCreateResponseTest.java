package com.shiori.review.dto.response;

import com.shiori.review.entity.ReviewStatus;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class DraftCreateResponseTest {

    @Test
    void returnsCreatedDraftIdAndStatus() {
        DraftCreateResponse response = DraftCreateResponse.of(620L);

        assertEquals(620L, response.id());
        assertEquals(ReviewStatus.DRAFT, response.status());
    }
}
