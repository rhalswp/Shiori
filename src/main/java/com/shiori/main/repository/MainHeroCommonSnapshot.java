package com.shiori.main.repository;

public record MainHeroCommonSnapshot(
        Long recentlyReadBookId,
        Long emotionId,
        Long emotionBookId,
        Long genreId,
        Long genreBookId
) {
}