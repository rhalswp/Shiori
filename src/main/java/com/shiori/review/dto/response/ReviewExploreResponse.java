package com.shiori.review.dto.response;

import java.util.List;

public record ReviewExploreResponse(
        List<UserReviewSummaryResponse> content,
        String nextCursor,
        boolean hasNext
) {

    public ReviewExploreResponse {
        content = List.copyOf(content);
    }
}