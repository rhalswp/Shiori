package com.shiori.review.dto.response;

import java.time.OffsetDateTime;

public record DraftSummaryResponse(
        Long id,
        String title,
        String bookTitle,
        OffsetDateTime updatedAt
) {
}
