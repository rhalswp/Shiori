package com.shiori.search.service;

import com.shiori.global.exception.BusinessException;
import com.shiori.search.document.BookSearchDocument;
import com.shiori.search.document.ReviewSearchDocument;
import com.shiori.search.document.UserSearchDocument;
import com.shiori.search.dto.response.SearchSuggestResponse;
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
class SearchSuggestServiceTest {

    @Mock
    private ElasticsearchOperations operations;

    private SearchSuggestService service;

    @BeforeEach
    void setUp() {
        service = new SearchSuggestService(operations);
    }

    @Test
    void returnsExactBookOnlyWhenExactBookExists() {
        BookSearchDocument exactBook =
                new BookSearchDocument(
                        1L,
                        "데미안",
                        "데미안",
                        "ㄷㅁㅇ",
                        "헤르만 헤세",
                        "민음사",
                        "book-image",
                        List.of()
                );

        when(operations.search(
                any(NativeQuery.class),
                eq(BookSearchDocument.class)
        )).thenAnswer(
                ignored -> searchHits(List.of(exactBook))
        );

        when(operations.search(
                any(NativeQuery.class),
                eq(ReviewSearchDocument.class)
        )).thenAnswer(
                ignored -> searchHits(List.of())
        );

        when(operations.search(
                any(NativeQuery.class),
                eq(UserSearchDocument.class)
        )).thenAnswer(
                ignored -> searchHits(List.of())
        );

        SearchSuggestResponse response =
                service.suggest("데미안");

        assertEquals(1, response.books().size());
        assertEquals("데미안", response.books().get(0).title());

        verify(
                operations,
                times(1)
        ).search(
                any(NativeQuery.class),
                eq(BookSearchDocument.class)
        );
    }

    @Test
    void searchesPartialBookWhenExactBookDoesNotExist() {
        BookSearchDocument relatedBook =
                new BookSearchDocument(
                        2L,
                        "데미안과 성장",
                        "데미안과 성장",
                        "ㄷㅁㅇㄱㅅㅈ",
                        "작가",
                        "출판사",
                        "book-image",
                        List.of()
                );

        when(operations.search(
                any(NativeQuery.class),
                eq(BookSearchDocument.class)
        )).thenAnswer(
                ignored -> searchHits(List.of())
        ).thenAnswer(
                ignored -> searchHits(List.of(relatedBook))
        );

        when(operations.search(
                any(NativeQuery.class),
                eq(ReviewSearchDocument.class)
        )).thenAnswer(
                ignored -> searchHits(List.of())
        );

        when(operations.search(
                any(NativeQuery.class),
                eq(UserSearchDocument.class)
        )).thenAnswer(
                ignored -> searchHits(List.of())
        );

        SearchSuggestResponse response =
                service.suggest("데미");

        assertEquals(1, response.books().size());
        assertEquals(
                "데미안과 성장",
                response.books().get(0).title()
        );

        verify(
                operations,
                times(2)
        ).search(
                any(NativeQuery.class),
                eq(BookSearchDocument.class)
        );
    }

    @Test
    void performsInitialSearch() {
        BookSearchDocument book =
                new BookSearchDocument(
                        1L,
                        "데미안",
                        "데미안",
                        "ㄷㅁㅇ",
                        "헤르만 헤세",
                        "민음사",
                        "book-image",
                        List.of()
                );

        when(operations.search(
                any(NativeQuery.class),
                eq(BookSearchDocument.class)
        )).thenAnswer(
                ignored -> searchHits(List.of(book))
        );

        when(operations.search(
                any(NativeQuery.class),
                eq(ReviewSearchDocument.class)
        )).thenAnswer(
                ignored -> searchHits(List.of())
        );

        when(operations.search(
                any(NativeQuery.class),
                eq(UserSearchDocument.class)
        )).thenAnswer(
                ignored -> searchHits(List.of())
        );

        SearchSuggestResponse response =
                service.suggest("ㄷㅁㅇ");

        assertEquals(1, response.books().size());
        assertEquals("데미안", response.books().get(0).title());
    }

    @Test
    void rejectsHashtagSearchInGeneralSearchService() {
        assertThrows(
                BusinessException.class,
                () -> service.suggest("#독서")
        );

        verifyNoInteractions(operations);
    }

    @Test
    void rejectsKeywordLongerThanLimit() {
        assertThrows(
                BusinessException.class,
                () -> service.suggest("a".repeat(51))
        );

        verifyNoInteractions(operations);
    }

    @SuppressWarnings("unchecked")
    private <T> SearchHits<T> searchHits(List<T> contents) {
        SearchHits<T> hits = mock(SearchHits.class);

        List<SearchHit<T>> searchHits = contents.stream()
                .map(content -> {
                    SearchHit<T> hit = mock(SearchHit.class);
                    when(hit.getContent()).thenReturn(content);
                    return hit;
                })
                .toList();

        when(hits.getSearchHits()).thenReturn(searchHits);

        return hits;
    }
}