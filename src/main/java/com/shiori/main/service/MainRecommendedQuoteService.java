package com.shiori.main.service;

import com.shiori.quote.dto.response.QuoteResponse;
import com.shiori.quote.dto.response.QuotesResponse;
import com.shiori.quote.repository.QuoteRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class MainRecommendedQuoteService {

    private final QuoteRepository quoteRepository;

    public QuotesResponse getRecommendedQuotes() {
        return new QuotesResponse(
                quoteRepository.findRandomQuotes().stream()
                        .map(QuoteResponse::from)
                        .toList()
        );
    }
}