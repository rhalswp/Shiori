package com.shiori.search.dto.response;

import java.util.List;

public record ReviewSuggestionResponse(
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
        List<String> hashtags
) {
}