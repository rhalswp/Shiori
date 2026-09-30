package com.shiori.book.dto.response;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record BookDetailResponse(
        Long id,
        String isbn,
        String title,
        String author,
        String publisher,
        String thumbnailUrl,
        LocalDate publishedAt,
        String bookIntro,
        String toc,
        String authorIntro,
        GenreInfo genre,
        BigDecimal averageRating,
        int ratingCount,
        int reviewCount,
        int viewCount,
        boolean isWished,
        boolean isRead,
        List<EmotionInfo> topEmotions,
        List<HashtagInfo> popularHashtags
) {

    public record GenreInfo(
            Long id,
            String name
    ) {
    }

    public record EmotionInfo(
            Long emotionId,
            String name,
            BigDecimal score
    ) {
    }

    public record HashtagInfo(
            Long id,
            String name,
            long count
    ) {
    }
}