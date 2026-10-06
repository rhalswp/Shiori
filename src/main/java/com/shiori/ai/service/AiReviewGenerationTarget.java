package com.shiori.ai.service;

public record AiReviewGenerationTarget(
        Long bookId,
        String title,
        String author,
        String isbn,
        String contents
) {
}
