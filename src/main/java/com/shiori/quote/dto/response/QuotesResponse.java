package com.shiori.quote.dto.response;

import java.util.List;

public record QuotesResponse(
        List<QuoteResponse> quotes
) {
}