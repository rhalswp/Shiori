package com.shiori.review.service;

import com.shiori.book.entity.Book;
import com.shiori.book.repository.BookStatsRepository;
import com.shiori.book.service.BookReadService;
import com.shiori.user.entity.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.OffsetDateTime;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ReviewPublishEffectsServiceTest {

    private BookReadService bookReadService;
    private BookStatsRepository bookStatsRepository;
    private ReviewPublishEffectsService effectsService;

    @BeforeEach
    void setUp() {
        bookReadService = mock(BookReadService.class);
        bookStatsRepository =
                mock(BookStatsRepository.class);

        effectsService =
                new ReviewPublishEffectsService(
                        bookReadService,
                        bookStatsRepository
                );
    }

    @Test
    void appliesBookStats() {
        User user = mock(User.class);
        Book book = mock(Book.class);
        OffsetDateTime publishedAt =
                OffsetDateTime.now();

        when(book.getId()).thenReturn(2L);

        effectsService.apply(
                user,
                book,
                (short) 8,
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
    }
}