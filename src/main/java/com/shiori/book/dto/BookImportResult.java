package com.shiori.book.dto;

public record BookImportResult(
        Long bookId,
        boolean created
) {
}