package com.shiori.main.dto.response;

import com.shiori.book.entity.Book;
import com.shiori.main.entity.RecommendationStrategy;
import com.shiori.main.entity.UserRecommendation;

public record MainHeroPersonalResponse(
        RecommendationStrategy strategy,
        BookSummary book,
        String reason
) {
    public static MainHeroPersonalResponse from(
            UserRecommendation recommendation
    ) {
        Book book = recommendation.getBook();

        return new MainHeroPersonalResponse(
                recommendation.getStrategy(),
                new BookSummary(
                        book.getId(),
                        book.getTitle(),
                        book.getAuthor(),
                        book.getThumbnailUrl()
                ),
                recommendation.getReason()
        );
    }

    public record BookSummary(
            Long id,
            String title,
            String author,
            String thumbnailUrl
    ) {
    }
}