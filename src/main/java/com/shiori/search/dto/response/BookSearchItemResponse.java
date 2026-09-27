package com.shiori.search.dto.response;

import com.shiori.search.document.BookSearchDocument;

import java.math.BigDecimal;
import java.math.RoundingMode;

public record BookSearchItemResponse(
        Long id,
        String isbn,
        String title,
        String author,
        String publisher,
        String thumbnailUrl,
        BigDecimal averageRating,
        int ratingCount,
        int reviewCount,
        int wishCount,
        int viewCount
) {

    public static BookSearchItemResponse from(
            BookSearchDocument document
    ) {
        int ratingSum = safeInt(document.getRatingSum());
        int ratingCount = safeInt(document.getRatingCount());

        BigDecimal averageRating =
                ratingCount == 0
                        ? BigDecimal.ZERO.setScale(
                        1,
                        RoundingMode.HALF_UP
                )
                        : BigDecimal.valueOf(ratingSum)
                          .divide(
                                  BigDecimal.valueOf(ratingCount),
                                  1,
                                  RoundingMode.HALF_UP
                          );

        return new BookSearchItemResponse(
                document.getId(),
                document.getIsbn(),
                document.getTitle(),
                document.getAuthor(),
                document.getPublisher(),
                document.getThumbnailUrl(),
                averageRating,
                ratingCount,
                safeInt(document.getReviewCount()),
                safeInt(document.getWishCount()),
                safeInt(document.getViewCount())
        );
    }

    private static int safeInt(Integer value) {
        return value == null ? 0 : value;
    }
}