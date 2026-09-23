package com.shiori.book.dto.response;

/** 리뷰 작성용 외부 도서 검색 결과 한 건이다. */
public record ExternalBookResponse(
        String isbn,
        String title,
        String author,
        String publisher,
        String thumbnailUrl,
        Long bookId
) {
}