package com.shiori.book.dto.response;

import java.time.OffsetDateTime;

public record BookReadResponse(
        boolean isWished,
        boolean isRead,
        OffsetDateTime readAt
) {

    public static BookReadResponse read(
            OffsetDateTime readAt
    ) {
        return new BookReadResponse(
                false,
                true,
                readAt
        );
    }
}