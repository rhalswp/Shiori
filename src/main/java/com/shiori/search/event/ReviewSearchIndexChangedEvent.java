package com.shiori.search.event;

public record ReviewSearchIndexChangedEvent(
        Long reviewId,
        Long bookId,
        Long authorUserId
) {
}