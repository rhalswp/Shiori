package com.shiori.search.service;

import com.shiori.global.exception.BusinessException;
import com.shiori.search.document.BookSearchDocument;
import com.shiori.search.dto.response.BookSearchResponse;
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
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class BookSearchServiceTest {

    @Mock
    private ElasticsearchOperations operations;

    private BookSearchService service;

    @BeforeEach
    void setUp() {
        service = new BookSearchService(operations);
    }

    @Test
    void returnsExactMatchFirst() {
        BookSearchDocument book =
                new BookSearchDocument(
                        21L,
                        "데미안",
                        "데미안",
                        "ㄷㅁㅇ",
                        "헤르만 헤세",
                        "민음사",
                        "book-image",
                        List.of("고전")
                );

        SearchHits<BookSearchDocument> hits =
                searchHits(List.of(book));

        when(operations.search(
                any(NativeQuery.class),
                eq(BookSearchDocument.class)
        )).thenReturn(hits);

        BookSearchResponse response =
                service.search(
                        "데미안",
                        null,
                        null,
                        "RELEVANCE",
                        0,
                        12
                );

        assertEquals(1, response.content().size());
        assertEquals("데미안", response.content().get(0).title());
        assertEquals(1, response.totalElements());
        assertEquals(1, response.totalPages());

        verify(operations, times(1)).search(
                any(NativeQuery.class),
                eq(BookSearchDocument.class)
        );
    }

    @Test
    void returnsPartialMatchInSingleSearch() {
        BookSearchDocument relatedBook =
                new BookSearchDocument(
                        22L,
                        "데미안과 성장",
                        "데미안과 성장",
                        "ㄷㅁㅇㄱㅅㅈ",
                        "테스트 작가",
                        "시오리 출판사",
                        "book-image",
                        List.of("성장")
                );

        SearchHits<BookSearchDocument> relatedHits =
                searchHits(List.of(relatedBook));

        when(operations.search(
                any(NativeQuery.class),
                eq(BookSearchDocument.class)
        )).thenReturn(relatedHits);

        BookSearchResponse response =
                service.search(
                        "데미",
                        null,
                        null,
                        "RELEVANCE",
                        0,
                        12
                );

        assertEquals(1, response.content().size());
        assertEquals(
                "데미안과 성장",
                response.content().get(0).title()
        );

        verify(operations, times(1)).search(
                any(NativeQuery.class),
                eq(BookSearchDocument.class)
        );
    }

    @Test
    void performsInitialSearch() {
        BookSearchDocument book =
                new BookSearchDocument(
                        21L,
                        "데미안",
                        "데미안",
                        "ㄷㅁㅇ",
                        "헤르만 헤세",
                        "민음사",
                        "book-image",
                        List.of()
                );

        SearchHits<BookSearchDocument> hits =
                searchHits(List.of(book));

        when(operations.search(
                any(NativeQuery.class),
                eq(BookSearchDocument.class)
        )).thenReturn(hits);

        BookSearchResponse response =
                service.search(
                        "ㄷㅁㅇ",
                        null,
                        null,
                        "RELEVANCE",
                        0,
                        12
                );

        assertEquals(1, response.content().size());
        assertEquals(
                "데미안",
                response.content().get(0).title()
        );
    }

    @Test
    void searchesWithGenreFilter() {
        BookSearchDocument book =
                new BookSearchDocument(
                        21L,
                        "데미안",
                        "데미안",
                        "ㄷㅁㅇ",
                        "헤르만 헤세",
                        "민음사",
                        "book-image",
                        List.of()
                );

        SearchHits<BookSearchDocument> hits =
                searchHits(List.of(book));

        when(operations.search(
                any(NativeQuery.class),
                eq(BookSearchDocument.class)
        )).thenReturn(hits);

        BookSearchResponse response =
                service.search(
                        null,
                        List.of(9L),
                        null,
                        "RELEVANCE",
                        0,
                        12
                );

        assertEquals(1, response.content().size());
        assertEquals(21L, response.content().get(0).id());
    }

    @Test
    void rejectsHashtagSearch() {
        assertThrows(
                BusinessException.class,
                () -> service.search(
                        "#독서",
                        null,
                        null,
                        "RELEVANCE",
                        0,
                        12
                )
        );

        verifyNoInteractions(operations);
    }

    @Test
    void rejectsNonPositiveGenreId() {
        assertThrows(
                BusinessException.class,
                () -> service.search(
                        "데미안",
                        List.of(0L),
                        null,
                        "RELEVANCE",
                        0,
                        12
                )
        );

        verifyNoInteractions(operations);
    }

    @Test
    void rejectsInvalidPageSize() {
        assertThrows(
                BusinessException.class,
                () -> service.search(
                        "데미안",
                        null,
                        null,
                        "RELEVANCE",
                        0,
                        0
                )
        );

        verifyNoInteractions(operations);
    }

    @SuppressWarnings("unchecked")
    private SearchHits<BookSearchDocument> searchHits(
            List<BookSearchDocument> documents
    ) {
        SearchHits<BookSearchDocument> hits =
                mock(SearchHits.class);

        List<SearchHit<BookSearchDocument>> searchHits =
                documents.stream()
                        .map(document -> {
                            SearchHit<BookSearchDocument> hit =
                                    mock(SearchHit.class);

                            when(hit.getContent())
                                    .thenReturn(document);

                            return hit;
                        })
                        .toList();

        when(hits.getSearchHits())
                .thenReturn(searchHits);

        when(hits.getTotalHits())
                .thenReturn((long) documents.size());

        return hits;
    }

}