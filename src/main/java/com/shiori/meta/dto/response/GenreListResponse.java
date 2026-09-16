package com.shiori.meta.dto.response;

import java.util.List;

public record GenreListResponse(
        List<GenreResponse> genres
) {
}