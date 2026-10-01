package com.shiori.user.dto.response;

import java.time.OffsetDateTime;

public record LibraryItemResponse(
        BookInfo book,
        ReviewInfo review,
        OffsetDateTime savedAt
) {

    public record BookInfo(
            Long id,
            String title,
            String author,
            String thumbnailUrl
    ) {
    }

    public record ReviewInfo(
            Long id,
            String title,
            String thumbnailUrl
    ) {
    }
}