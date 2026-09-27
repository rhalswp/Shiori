package com.shiori.main.dto.response;

import java.util.List;

public record CuratedReviewsResponse(
        List<CuratedReviewResponse> reviews
) {
}