package com.shiori.search.service;

import com.shiori.search.document.BookSearchDocument;
import com.shiori.search.document.HashtagSearchDocument;
import com.shiori.search.document.ReviewSearchDocument;
import com.shiori.search.document.UserSearchDocument;
import com.shiori.search.dto.request.IntegratedSearchType;
import com.shiori.search.dto.response.HashtagSearchItemResponse;
import com.shiori.search.dto.response.IntegratedSearchPageResponse;
import com.shiori.search.dto.response.IntegratedSearchResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Sort;
import org.springframework.data.elasticsearch.core.ElasticsearchOperations;
import org.springframework.data.elasticsearch.core.SearchHit;
import org.springframework.data.elasticsearch.core.SearchHits;
import org.springframework.data.elasticsearch.core.query.Query;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.times;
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

    @Mock
    private SearchHits<HashtagSearchDocument> hashtagHits;

    @Mock
    private SearchHit<HashtagSearchDocument> hashtagHit;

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

        when(operations.search(
                any(Query.class),
                eq(HashtagSearchDocument.class)
        )).thenReturn(hashtagHits);

        when(bookHits.getTotalHits()).thenReturn(0L);
        when(reviewHits.getTotalHits()).thenReturn(0L);
        when(userHits.getTotalHits()).thenReturn(0L);
        when(hashtagHits.getTotalHits()).thenReturn(1L);

        when(bookHits.getSearchHits()).thenReturn(List.of());
        when(reviewHits.getSearchHits()).thenReturn(List.of());

        when(hashtagHit.getContent()).thenReturn(
                new HashtagSearchDocument(
                        9L,
                        "고전",
                        "고전",
                        List.of("고전", "전"),
                        12
                )
        );

        when(hashtagHits.getSearchHits())
                .thenReturn(List.of(hashtagHit));
    }

    @Test
    void searchesHashtagsByUsageCount() {
        IntegratedSearchResponse response = service.search(
                "고전",
                IntegratedSearchType.HASHTAG,
                List.of(-1L),
                List.of(-1L),
                "VIEW",
                0,
                12
        );

        assertEquals("고전", response.keyword());
        assertEquals(1L, response.counts().hashtag());
        assertTrue(
                response.result()
                        instanceof IntegratedSearchPageResponse
        );

        IntegratedSearchPageResponse page =
                (IntegratedSearchPageResponse) response.result();

        assertEquals(1L, page.totalElements());
        assertEquals(1, page.content().size());

        HashtagSearchItemResponse item =
                (HashtagSearchItemResponse) page.content().getFirst();

        assertEquals(9L, item.id());
        assertEquals("고전", item.name());
        assertEquals(12, item.usageCount());

        ArgumentCaptor<Query> queryCaptor =
                ArgumentCaptor.forClass(Query.class);

        verify(operations, times(2)).search(
                queryCaptor.capture(),
                eq(HashtagSearchDocument.class)
        );

        Query resultQuery =
                queryCaptor.getAllValues().getLast();

        assertEquals(
                Sort.by(
                        Sort.Order.desc("usageCount"),
                        Sort.Order.asc("id")
                ),
                resultQuery.getPageable().getSort()
        );
    }
}