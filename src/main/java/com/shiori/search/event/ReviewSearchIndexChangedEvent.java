package com.shiori.search.event;

import java.util.Set;

public record ReviewSearchIndexChangedEvent(
        Long reviewId,
        Long bookId,
        Long authorUserId,
        Set<Long> hashtagIds
) {

    public ReviewSearchIndexChangedEvent {
        hashtagIds = Set.copyOf(hashtagIds);
    }

    public ReviewSearchIndexChangedEvent(
            Long reviewId,
            Long bookId,
            Long authorUserId
    ) {
        this(
                reviewId,
                bookId,
                authorUserId,
                Set.of()
        );
    }
}