package com.shiori.search.service;

import com.shiori.book.entity.Book;
import com.shiori.book.repository.BookRepository;
import com.shiori.book.repository.BookEmotionRepository;
import com.shiori.review.entity.ReviewStatus;
import com.shiori.review.repository.ReviewRepository;
import com.shiori.search.document.BookSearchDocument;
import com.shiori.search.document.ReviewSearchDocument;
import com.shiori.search.document.UserSearchDocument;
import com.shiori.user.repository.UserRepository;
import com.shiori.review.repository.HashtagRepository;
import com.shiori.search.document.HashtagSearchDocument;
import com.shiori.review.entity.Hashtag;
import org.mockito.ArgumentCaptor;
import static org.junit.jupiter.api.Assertions.assertEquals;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.elasticsearch.core.ElasticsearchOperations;
import org.springframework.data.elasticsearch.core.IndexOperations;
import org.springframework.data.elasticsearch.core.SearchHit;
import org.springframework.data.elasticsearch.core.SearchHitsIterator;
import org.springframework.data.elasticsearch.core.query.Query;
import org.springframework.data.elasticsearch.core.document.Document;

import java.util.List;
import java.util.Map;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SearchIndexServiceTest {

    @Mock
    private ElasticsearchOperations operations;

    @Mock
    private BookRepository bookRepository;

    @Mock
    private ReviewRepository reviewRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private BookEmotionRepository bookEmotionRepository;

    @Mock
    private IndexOperations bookIndexOperations;

    @Mock
    private IndexOperations reviewIndexOperations;

    @Mock
    private IndexOperations userIndexOperations;

    @Mock
    private HashtagRepository hashtagRepository;

    @Mock
    private SearchHitsIterator<BookSearchDocument> bookHits;

    @Mock
    private SearchHitsIterator<ReviewSearchDocument> reviewHits;

    @Mock
    private SearchHitsIterator<UserSearchDocument> userHits;

    @Mock
    private SearchHitsIterator<HashtagSearchDocument> hashtagHits;

    @Mock
    private IndexOperations hashtagIndexOperations;

    private SearchIndexService service;

    @BeforeEach
    void setUp() {
        service = new SearchIndexService(
                operations,
                bookRepository,
                reviewRepository,
                userRepository,
                bookEmotionRepository,
                hashtagRepository
        );

        when(operations.indexOps(BookSearchDocument.class))
                .thenReturn(bookIndexOperations);
        when(operations.indexOps(ReviewSearchDocument.class))
                .thenReturn(reviewIndexOperations);
        when(operations.indexOps(UserSearchDocument.class))
                .thenReturn(userIndexOperations);
        when(operations.indexOps(HashtagSearchDocument.class))
                .thenReturn(hashtagIndexOperations);

        Map<String, Object> existingMapping = Map.of(
                "properties",
                Map.of(
                        "searchSuffixes",
                        Map.of("type", "keyword")
                )
        );

        when(bookIndexOperations.exists()).thenReturn(true);
        when(reviewIndexOperations.exists()).thenReturn(true);
        when(userIndexOperations.exists()).thenReturn(true);
        when(hashtagIndexOperations.exists()).thenReturn(true);

        when(bookIndexOperations.getMapping())
                .thenReturn(existingMapping);
        when(reviewIndexOperations.getMapping())
                .thenReturn(existingMapping);
        when(userIndexOperations.getMapping())
                .thenReturn(existingMapping);
        when(hashtagIndexOperations.getMapping())
                .thenReturn(existingMapping);

        when(bookIndexOperations.putMapping(any(Document.class)))
                .thenReturn(true);
        when(reviewIndexOperations.putMapping(any(Document.class)))
                .thenReturn(true);
        when(userIndexOperations.putMapping(any(Document.class)))
                .thenReturn(true);
        when(hashtagIndexOperations.putMapping(any(Document.class)))
                .thenReturn(true);

        when(reviewRepository.findSearchableReviews(
                ReviewStatus.PUBLISHED
        )).thenReturn(List.of());
        when(bookRepository.findAll()).thenReturn(List.of());
        when(userRepository.findActiveUsers()).thenReturn(List.of());
        when(hashtagRepository.findAll()).thenReturn(List.of());

        when(operations.searchForStream(
                any(Query.class),
                eq(BookSearchDocument.class)
        )).thenReturn(bookHits);
        when(operations.searchForStream(
                any(Query.class),
                eq(ReviewSearchDocument.class)
        )).thenReturn(reviewHits);
        when(operations.searchForStream(
                any(Query.class),
                eq(UserSearchDocument.class)
        )).thenReturn(userHits);

        when(operations.searchForStream(
                any(Query.class),
                eq(HashtagSearchDocument.class)
        )).thenReturn(hashtagHits);
    }

    @Test
    void indexesHashtags() {
        Hashtag hashtag = mock(Hashtag.class);

        when(hashtag.getId()).thenReturn(31L);
        when(hashtag.getName()).thenReturn("성장");
        when(hashtag.getUsageCount()).thenReturn(7);
        when(hashtagRepository.findAll())
                .thenReturn(List.of(hashtag));

        service.reindexAll();

        ArgumentCaptor<HashtagSearchDocument> captor =
                ArgumentCaptor.forClass(
                        HashtagSearchDocument.class
                );

        verify(operations).save(captor.capture());

        HashtagSearchDocument document = captor.getValue();

        assertEquals(31L, document.getId());
        assertEquals("성장", document.getName());
        assertEquals("성장", document.getNameExact());
        assertEquals(
                SearchSuffixes.from("성장"),
                document.getSearchSuffixes()
        );
        assertEquals(7, document.getUsageCount());
    }

    @Test
    void deletesDocumentMissingFromDatabase() {
        @SuppressWarnings("unchecked")
        SearchHit<BookSearchDocument> staleHit =
                mock(SearchHit.class);

        when(bookHits.hasNext()).thenReturn(true, false);
        when(bookHits.next()).thenReturn(staleHit);
        when(staleHit.getId()).thenReturn("999");

        service.reindexAll();

        verify(operations).delete(
                "999",
                BookSearchDocument.class
        );
    }

    @Test
    void keepsDocumentPresentInDatabase() {
        Book book = mock(Book.class);
        when(book.getId()).thenReturn(21L);
        when(book.getTitle()).thenReturn("데미안");
        when(bookRepository.findAll()).thenReturn(List.of(book));

        @SuppressWarnings("unchecked")
        SearchHit<BookSearchDocument> currentHit =
                mock(SearchHit.class);

        when(bookHits.hasNext()).thenReturn(true, false);
        when(bookHits.next()).thenReturn(currentHit);
        when(currentHit.getId()).thenReturn("21");

        service.reindexAll();

        verify(operations, never()).delete(
                "21",
                BookSearchDocument.class
        );
    }
}