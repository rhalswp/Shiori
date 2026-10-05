package com.shiori.book.dto;

import java.time.LocalDate;

public record BookImportData(
        String isbn,
        String title,
        String author,
        String publisher,
        String thumbnailUrl,
        String contents,
        LocalDate publishedAt,
        String subject,
        String toc
) {
}