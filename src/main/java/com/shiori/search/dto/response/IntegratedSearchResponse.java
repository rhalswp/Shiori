package com.shiori.search.dto.response;

import java.util.List;

public record IntegratedSearchResponse(
        String keyword,
        IntegratedSearchCountResponse counts,
        List<RelatedSearchItemResponse> related,
        Object result
) {
}