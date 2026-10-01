package com.shiori.user.dto.response;

import java.util.List;

public record LibraryListResponse(
        List<LibraryItemResponse> content,
        int page,
        int size,
        long totalElements,
        int totalPages,
        boolean first,
        boolean last
) {
}