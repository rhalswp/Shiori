package com.shiori.main.dto.response;

import java.time.LocalDate;
import java.util.List;

public record RecommendedBooksResponse(
        LocalDate generatedDate,
        List<RecommendedBookResponse> books
) {
}