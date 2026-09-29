package com.shiori.search.dto.response;

public record HashtagSearchItemResponse(
        Long id,
        String name,
        int usageCount
) {
}