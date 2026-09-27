package com.shiori.main.dto.response;

import java.util.List;

public record PopularReviewsResponse(
        List<PopularReviewResponse> reviews
) {
}