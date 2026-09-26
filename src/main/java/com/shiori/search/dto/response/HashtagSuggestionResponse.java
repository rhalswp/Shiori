package com.shiori.search.dto.response;

public record HashtagSuggestionResponse(
        Long id,
        String name,
        int usageCount
) {
}