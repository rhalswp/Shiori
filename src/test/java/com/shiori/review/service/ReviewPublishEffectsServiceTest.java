package com.shiori.review.service;

import com.shiori.book.entity.Book;
import com.shiori.book.repository.BookStatsRepository;
import com.shiori.book.service.BookEmotionStatsService;
import com.shiori.book.service.BookReadService;
import com.shiori.review.entity.Hashtag;
import com.shiori.review.repository.HashtagStatsRepository;
import com.shiori.user.entity.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.OffsetDateTime;
import java.util.Set;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ReviewPublishEffectsServiceTest {

    private BookReadService bookReadService;
    private BookStatsRepository bookStatsRepository;
    private HashtagStatsRepository hashtagStatsRepository;
    private BookEmotionStatsService emotionStatsService;
    private ReviewPublishEffectsService effectsService;

    @BeforeEach
    void setUp() {
        bookReadService =
                mock(BookReadService.class);
        bookStatsRepository =
                mock(BookStatsRepository.class);
        hashtagStatsRepository =
                mock(HashtagStatsRepository.class);
        emotionStatsService =
                mock(BookEmotionStatsService.class);

        effectsService =
                new ReviewPublishEffectsService(
                        bookReadService,
                        bookStatsRepository,
                        hashtagStatsRepository,
                        emotionStatsService
                );
    }

    @Test
    void appliesPublishStats() {
        User user = mock(User.class);
        Book book = mock(Book.class);
        Hashtag hashtag = mock(Hashtag.class);

        OffsetDateTime publishedAt =
                OffsetDateTime.now();

        when(book.getId()).thenReturn(2L);
        when(hashtag.getId()).thenReturn(3L);

        effectsService.apply(
                user,
                book,
                (short) 8,
                Set.of(hashtag),
                publishedAt
        );

        verify(bookReadService).markRead(
                user,
                book,
                publishedAt
        );

        verify(bookStatsRepository)
                .incrementPublishedReviewStats(
                        2L,
                        (short) 8
                );

        verify(hashtagStatsRepository)
                .incrementUsageCounts(
                        Set.of(3L)
                );

        verify(emotionStatsService)
                .refresh(book);
    }

    @Test
    void skipsEmptyHashtags() {
        User user = mock(User.class);
        Book book = mock(Book.class);

        OffsetDateTime publishedAt =
                OffsetDateTime.now();

        when(book.getId()).thenReturn(2L);

        effectsService.apply(
                user,
                book,
                (short) 8,
                Set.of(),
                publishedAt
        );

        verify(hashtagStatsRepository, never())
                .incrementUsageCounts(
                        Set.of()
                );

        verify(emotionStatsService)
                .refresh(book);
    }
}