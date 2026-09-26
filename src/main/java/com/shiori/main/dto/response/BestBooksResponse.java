package com.shiori.main.dto.response;

import java.util.List;

public record BestBooksResponse(
        List<BestBookResponse> books
) {
}