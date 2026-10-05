package com.shiori.book.dto;

public record BookImportItemResult(
        String isbn,
        String title,
        BookImportStatus status,
        Long bookId,
        String message
) {
}