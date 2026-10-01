package com.shiori.main.service;

import com.shiori.book.entity.Book;
import com.shiori.quote.dto.response.QuoteResponse;
import com.shiori.quote.dto.response.QuotesResponse;
import com.shiori.quote.entity.Quote;
import com.shiori.quote.repository.QuoteRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MainRecommendedQuoteServiceTest {

    @Mock
    private QuoteRepository quoteRepository;

    @InjectMocks
    private MainRecommendedQuoteService service;

    @Test
    void returnsRecommendedQuotes() {
        Quote first = mockQuote(1L, 10L, "첫 번째 문장");
        Quote second = mockQuote(2L, 20L, "두 번째 문장");

        when(quoteRepository.findRandomQuotes())
                .thenReturn(List.of(first, second));

        QuotesResponse response = service.getRecommendedQuotes();

        assertThat(response.quotes()).containsExactly(
                new QuoteResponse(1L, 10L, "첫 번째 문장"),
                new QuoteResponse(2L, 20L, "두 번째 문장")
        );

        verify(quoteRepository).findRandomQuotes();
    }

    @Test
    void returnsEmptyListWhenNoQuotesExist() {
        when(quoteRepository.findRandomQuotes())
                .thenReturn(List.of());

        QuotesResponse response = service.getRecommendedQuotes();

        assertThat(response.quotes()).isEmpty();

        verify(quoteRepository).findRandomQuotes();
    }

    private Quote mockQuote(Long id, Long bookId, String content) {
        Quote quote = mock(Quote.class);
        Book book = mock(Book.class);

        when(quote.getId()).thenReturn(id);
        when(quote.getBook()).thenReturn(book);
        when(book.getId()).thenReturn(bookId);
        when(quote.getContent()).thenReturn(content);

        return quote;
    }
}