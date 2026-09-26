package com.shiori.search.dto.response;

import java.util.List;

public record BookSuggestionResponse(
        Long id,
        String title,
        String author,
        String publisher,
        String thumbnailUrl,
        List<String> hashtags
) {
}