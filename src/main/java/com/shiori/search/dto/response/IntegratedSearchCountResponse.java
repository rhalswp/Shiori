package com.shiori.search.dto.response;

public record IntegratedSearchCountResponse(
        long book,
        long review,
        long user,
        long hashtag
) {
}