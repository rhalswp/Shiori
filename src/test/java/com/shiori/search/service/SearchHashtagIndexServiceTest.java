package com.shiori.search.service;

import com.shiori.book.repository.BookEmotionRepository;
import com.shiori.book.repository.BookRepository;
import com.shiori.review.entity.Hashtag;
import com.shiori.review.repository.HashtagRepository;
import com.shiori.review.repository.ReviewRepository;
import com.shiori.search.document.HashtagSearchDocument;
import com.shiori.user.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.elasticsearch.core.ElasticsearchOperations;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SearchHashtagIndexServiceTest {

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
    private HashtagRepository hashtagRepository;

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
    }

    @Test
    void savesExistingHashtag() {
        Hashtag hashtag = org.mockito.Mockito.mock(
                Hashtag.class
        );

        when(hashtag.getId()).thenReturn(30L);
        when(hashtag.getName()).thenReturn("성장");
        when(hashtag.getUsageCount()).thenReturn(7);

        when(hashtagRepository.findById(30L))
                .thenReturn(Optional.of(hashtag));

        service.syncHashtag(30L);

        ArgumentCaptor<HashtagSearchDocument> captor =
                ArgumentCaptor.forClass(
                        HashtagSearchDocument.class
                );

        verify(operations).save(captor.capture());

        HashtagSearchDocument document = captor.getValue();

        assertEquals(30L, document.getId());
        assertEquals("성장", document.getName());
        assertEquals("성장", document.getNameExact());
        assertEquals(
                SearchSuffixes.from("성장"),
                document.getSearchSuffixes()
        );
        assertEquals(7, document.getUsageCount());

        verify(operations, never()).delete(
                "30",
                HashtagSearchDocument.class
        );
    }

    @Test
    void deletesMissingHashtag() {
        when(hashtagRepository.findById(30L))
                .thenReturn(Optional.empty());

        service.syncHashtag(30L);

        verify(operations).delete(
                "30",
                HashtagSearchDocument.class
        );
        verify(operations, never()).save(
                org.mockito.ArgumentMatchers.any(
                        HashtagSearchDocument.class
                )
        );
    }
}