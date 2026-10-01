package com.shiori.quote.dto.response;

import com.shiori.quote.entity.Quote;

public record QuoteResponse(
        Long id,
        Long bookId,
        String content
) {

    public static QuoteResponse from(Quote quote) {
        return new QuoteResponse(
                quote.getId(),
                quote.getBook().getId(),
                quote.getContent()
        );
    }
}