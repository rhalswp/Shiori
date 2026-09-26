package com.shiori.search.service;

import com.shiori.search.document.BookSearchDocument;
import com.shiori.search.document.ReviewSearchDocument;
import com.shiori.search.document.UserSearchDocument;
import com.shiori.search.dto.request.IntegratedSearchType;
import com.shiori.search.dto.response.IntegratedSearchResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.elasticsearch.client.elc.NativeQuery;
import org.springframework.data.elasticsearch.core.ElasticsearchOperations;
import org.springframework.data.elasticsearch.core.SearchHit;
import org.springframework.data.elasticsearch.core.SearchHits;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class IntegratedSearchServiceTest {

    @Mock
    private ElasticsearchOperations operations;

    @Mock
    private BookSearchService bookSearchService;

    private IntegratedSearchService service;

    @BeforeEach
    void setUp() {
        service = new IntegratedSearchService(
                operations,
                bookSearchService
        );
    }

    @Test
    void returnsNullResultForHashtagTab() {
        stubEmptySearchResults();

        IntegratedSearchResponse response =
                service.search(
                        "고전",
                        IntegratedSearchType.HASHTAG,
                        null,
                        null,
                        null,
                        0,
                        12
                );

        assertEquals(0L, response.counts().book());
        assertEquals(0L, response.counts().review());
        assertEquals(0L, response.counts().user());
        assertNull(response.result());

        verifyNoInteractions(bookSearchService);
    }

    private void stubEmptySearchResults() {
        SearchHits<BookSearchDocument> emptyBooks =
                emptySearchHits();

        SearchHits<ReviewSearchDocument> emptyReviews =
                emptySearchHits();

        SearchHits<UserSearchDocument> emptyUsers =
                emptySearchHits();

        when(emptyBooks.getSearchHits())
                .thenReturn(List.of());

        when(emptyReviews.getSearchHits())
                .thenReturn(List.of());

        when(operations.search(
                any(NativeQuery.class),
                eq(BookSearchDocument.class)
        )).thenReturn(emptyBooks);

        when(operations.search(
                any(NativeQuery.class),
                eq(ReviewSearchDocument.class)
        )).thenReturn(emptyReviews);

        when(operations.search(
                any(NativeQuery.class),
                eq(UserSearchDocument.class)
        )).thenReturn(emptyUsers);
    }

    @SuppressWarnings("unchecked")
    private <T> SearchHits<T> emptySearchHits() {
        SearchHits<T> hits = mock(SearchHits.class);

        when(hits.getTotalHits()).thenReturn(0L);

        return hits;
    }
}