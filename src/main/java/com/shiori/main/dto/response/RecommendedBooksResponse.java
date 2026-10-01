package com.shiori.main.dto.response;

import java.util.List;

public record RecommendedBooksResponse(
        List<RecommendedBookResponse> books
) {
}