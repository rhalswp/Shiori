package com.shiori.book.event;

public record BookReadCompletedEvent(
        Long userId,
        Long bookId
) {
}