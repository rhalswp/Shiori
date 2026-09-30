package com.shiori.main.dto.response;

public record MainHeroCommonResponse(
        BookSummary recentlyRead,
        ThemedBook emotion,
        ThemedBook genre
) {
    public record BookSummary(
            Long id,
            String title,
            String author,
            String thumbnailUrl
    ) {
    }

    public record ThemedBook(
            Long themeId,
            String themeName,
            BookSummary book
    ) {
    }
}