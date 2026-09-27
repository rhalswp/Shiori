package com.shiori.search.dto.response;

import java.util.List;

public record IntegratedSearchPageResponse(
        List<?> content,
        int page,
        int size,
        long totalElements,
        int totalPages,
        boolean first,
        boolean last
) {
}