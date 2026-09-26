package com.shiori.search.dto.response;

import java.time.OffsetDateTime;
import java.util.List;

public record IntegratedReviewSearchItemResponse(
        Long id,
        String title,
        Long bookId,
        String bookTitle,
        String bookAuthor,
        String bookPublisher,
        String bookThumbnailUrl,
        String authorNickname,
        String content,
        String thumbnailUrl,
        List<String> hashtags,
        OffsetDateTime publishedAt,
        int likeCount,
        int viewCount
) {
}