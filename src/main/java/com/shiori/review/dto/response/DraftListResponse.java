package com.shiori.review.dto.response;

import java.util.List;

public record DraftListResponse(
        List<DraftSummaryResponse> content,
        boolean hasNext
) {
}