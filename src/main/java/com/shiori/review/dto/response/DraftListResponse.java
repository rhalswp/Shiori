package com.shiori.review.dto.response;

import java.util.List;

public record DraftListResponse(
        List<DraftSummaryResponse> content,
        int page,
        int size,
        long totalElements,
        int totalPages,
        boolean first,
        boolean last
) {
}