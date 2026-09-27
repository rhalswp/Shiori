package com.shiori.search.dto.response;

import com.shiori.search.dto.request.IntegratedSearchType;

public record RelatedSearchItemResponse(
        IntegratedSearchType type,
        Long id,
        String title
) {
}