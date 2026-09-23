package com.shiori.book.dto.response;

import java.util.List;

/** 국립중앙도서관에서 검색한 도서 목록이다. */
public record ExternalBookSearchResponse(
        List<ExternalBookResponse> items
) {
}