package com.shiori.ai.service;

import com.shiori.book.entity.BookAnalysisStatus;

public record AiReviewGenerationTarget(
        Long bookId,
        String title,
        String author,
        String isbn,
        String contents,
        BookAnalysisStatus previousStatus,
        String previousFailReason
) {
}