package com.shiori.review.service;

import com.shiori.book.entity.Book;
import com.shiori.book.repository.BookStatsRepository;
import com.shiori.book.service.BookEmotionStatsService;
import com.shiori.review.entity.Hashtag;
import com.shiori.review.repository.HashtagStatsRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Set;

import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ReviewUpdateEffectsServiceTest {

    private static final Long BOOK_ID = 10L;

    @Mock
    private BookStatsRepository bookStatsRepository;

    @Mock
    private HashtagStatsRepository hashtagStatsRepository;

    @Mock
    private BookEmotionStatsService emotionStatsService;

    @Mock
    private Book book;

    @Mock
    private Hashtag firstHashtag;

    @Mock
    private Hashtag keptHashtag;

    @Mock
    private Hashtag addedHashtag;

    private ReviewUpdateEffectsService service;

    @BeforeEach
    void setUp() {
        service = new ReviewUpdateEffectsService(
                bookStatsRepository,
                hashtagStatsRepository,
                emotionStatsService
        );

        when(book.getId()).thenReturn(BOOK_ID);
    }

    @Test
    void updatesChangedStats() {
        when(firstHashtag.getId()).thenReturn(1L);
        when(keptHashtag.getId()).thenReturn(2L);
        when(addedHashtag.getId()).thenReturn(3L);

        service.apply(
                book,
                (short) 7,
                (short) 9,
                Set.of(
                        firstHashtag,
                        keptHashtag
                ),
                Set.of(
                        keptHashtag,
                        addedHashtag
                ),
                true
        );

        verify(bookStatsRepository)
                .updatePublishedReviewRating(
                        BOOK_ID,
                        2
                );

        verify(hashtagStatsRepository)
                .incrementUsageCounts(
                        Set.of(3L)
                );

        verify(hashtagStatsRepository)
                .decrementUsageCounts(
                        Set.of(1L)
                );

        verify(emotionStatsService)
                .refresh(book);
    }

    @Test
    void skipsUnchangedStats() {
        when(keptHashtag.getId()).thenReturn(2L);

        service.apply(
                book,
                (short) 8,
                (short) 8,
                Set.of(keptHashtag),
                Set.of(keptHashtag),
                false
        );

        verify(
                bookStatsRepository,
                never()
        ).updatePublishedReviewRating(
                BOOK_ID,
                0
        );

        verify(
                hashtagStatsRepository,
                never()
        ).incrementUsageCounts(
                Set.of()
        );

        verify(
                hashtagStatsRepository,
                never()
        ).decrementUsageCounts(
                Set.of()
        );

        verify(
                emotionStatsService,
                never()
        ).refresh(book);
    }
}