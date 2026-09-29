package com.shiori.search.service;

import com.shiori.search.document.BookSearchDocument;
import com.shiori.search.document.HashtagSearchDocument;
import com.shiori.search.document.ReviewSearchDocument;
import com.shiori.search.document.UserSearchDocument;
import com.shiori.search.dto.request.IntegratedSearchType;
import com.shiori.search.dto.response.BookSearchResponse;
import com.shiori.search.dto.response.IntegratedSearchResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.elasticsearch.core.ElasticsearchOperations;
import org.springframework.data.elasticsearch.core.SearchHits;
import org.springframework.data.elasticsearch.core.query.Query;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class IntegratedSearchServiceTest {

    @Mock
    private ElasticsearchOperations operations;

    @Mock
    private BookSearchService bookSearchService;

    @Mock
    private SearchHits<BookSearchDocument> bookHits;

    @Mock
    private SearchHits<ReviewSearchDocument> reviewHits;

    @Mock
    private SearchHits<UserSearchDocument> userHits;

    private IntegratedSearchService service;

    @BeforeEach
    void setUp() {
        service = new IntegratedSearchService(
                operations,
                bookSearchService
        );

        when(operations.search(
                any(Query.class),
                eq(BookSearchDocument.class)
        )).thenReturn(bookHits);

        when(operations.search(
                any(Query.class),
                eq(ReviewSearchDocument.class)
        )).thenReturn(reviewHits);

        when(operations.search(
                any(Query.class),
                eq(UserSearchDocument.class)
        )).thenReturn(userHits);

        when(bookHits.getTotalHits()).thenReturn(2L);
        when(reviewHits.getTotalHits()).thenReturn(3L);
        when(userHits.getTotalHits()).thenReturn(1L);

        when(bookHits.getSearchHits()).thenReturn(List.of());
        when(reviewHits.getSearchHits()).thenReturn(List.of());
    }

    @Test
    void returnsThreeCounts() {
        BookSearchResponse bookResponse =
                new BookSearchResponse(
                        List.of(),
                        0,
                        12,
                        0,
                        0,
                        true,
                        true
                );

        when(bookSearchService.search(
                "데미안",
                null,
                null,
                null,
                0,
                12
        )).thenReturn(bookResponse);

        IntegratedSearchResponse response =
                service.search(
                        "데미안",
                        IntegratedSearchType.BOOK,
                        null,
                        null,
                        null,
                        0,
                        12
                );

        assertEquals("데미안", response.keyword());
        assertEquals(2L, response.counts().book());
        assertEquals(3L, response.counts().review());
        assertEquals(1L, response.counts().user());
        assertSame(bookResponse, response.result());

        verify(
                operations,
                never()
        ).search(
                any(Query.class),
                eq(HashtagSearchDocument.class)
        );
    }
}