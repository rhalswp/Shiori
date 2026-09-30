package com.shiori.review.service;

import com.shiori.book.entity.Book;
import com.shiori.search.event.ReviewSearchIndexChangedEvent;
import com.shiori.book.repository.BookStatsRepository;
import com.shiori.book.service.BookEmotionStatsService;
import com.shiori.global.exception.BusinessException;
import com.shiori.global.exception.ErrorCode;
import com.shiori.review.entity.Hashtag;
import com.shiori.review.entity.Review;
import com.shiori.review.entity.ReviewStatus;
import com.shiori.review.repository.HashtagStatsRepository;
import com.shiori.review.repository.ReviewRepository;
import com.shiori.search.service.SearchIndexTaskEnqueueService;
import com.shiori.user.entity.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.OffsetDateTime;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import org.springframework.context.ApplicationEventPublisher;

class ReviewDeleteServiceTest {

    private ReviewRepository reviewRepository;
    private BookStatsRepository bookStatsRepository;
    private HashtagStatsRepository hashtagStatsRepository;
    private BookEmotionStatsService emotionStatsService;
    private ReviewDeleteService service;
    private ApplicationEventPublisher eventPublisher;
    private SearchIndexTaskEnqueueService searchIndexTaskEnqueueService;

    @BeforeEach
    void setUp() {
        reviewRepository =
                mock(ReviewRepository.class);

        bookStatsRepository =
                mock(BookStatsRepository.class);

        hashtagStatsRepository =
                mock(HashtagStatsRepository.class);

        emotionStatsService =
                mock(BookEmotionStatsService.class);

        eventPublisher = mock(ApplicationEventPublisher.class);

        searchIndexTaskEnqueueService =
                mock(SearchIndexTaskEnqueueService.class);

        service = new ReviewDeleteService(
                reviewRepository,
                bookStatsRepository,
                hashtagStatsRepository,
                emotionStatsService,
                eventPublisher,
                searchIndexTaskEnqueueService
        );

    }

    @Test
    void deletesOwnDraft() {
        User author = mock(User.class);
        Review review = mock(Review.class);

        when(author.getId()).thenReturn(7L);
        when(review.getUser()).thenReturn(author);

        when(review.getStatus())
                .thenReturn(ReviewStatus.DRAFT);

        when(reviewRepository.findByIdForUpdate(12L))
                .thenReturn(Optional.of(review));

        service.delete(7L, 12L);

        verify(review).delete(
                any(OffsetDateTime.class)
        );

        verifyNoInteractions(
                bookStatsRepository,
                hashtagStatsRepository,
                emotionStatsService,
                eventPublisher
        );
    }

    @Test
    void deletesPublishedReview() {
        User author = mock(User.class);
        Review review = mock(Review.class);
        Book book = mock(Book.class);
        Hashtag hashtag = mock(Hashtag.class);

        when(author.getId()).thenReturn(7L);
        when(book.getId()).thenReturn(20L);
        when(hashtag.getId()).thenReturn(30L);

        when(review.getUser()).thenReturn(author);
        when(review.getStatus())
                .thenReturn(ReviewStatus.PUBLISHED);
        when(review.getBook()).thenReturn(book);
        when(review.getRating()).thenReturn((short) 8);
        when(review.getHashtags())
                .thenReturn(Set.of(hashtag));

        when(reviewRepository.findByIdForUpdate(12L))
                .thenReturn(Optional.of(review));

        when(bookStatsRepository
                .decrementPublishedReviewStats(
                        20L,
                        (short) 8
                ))
                .thenReturn(1);

        when(hashtagStatsRepository
                .decrementUsageCounts(
                        Set.of(30L)
                ))
                .thenReturn(1);

        service.delete(7L, 12L);

        verify(review).delete(
                any(OffsetDateTime.class)
        );

        verify(bookStatsRepository)
                .decrementPublishedReviewStats(
                        20L,
                        (short) 8
                );

        verify(hashtagStatsRepository)
                .decrementUsageCounts(
                        Set.of(30L)
                );

        verify(eventPublisher).publishEvent(
                new ReviewSearchIndexChangedEvent(
                        12L,
                        20L,
                        7L,
                        Set.of(30L)
                )
        );

        verify(searchIndexTaskEnqueueService)
                .enqueueReviewChange(12L, 20L, 7L);

        verify(searchIndexTaskEnqueueService)
                .enqueueHashtagChanges(Set.of(30L));
    }

    @Test
    void deletesWithoutHashtags() {
        User author = mock(User.class);
        Review review = mock(Review.class);
        Book book = mock(Book.class);

        when(author.getId()).thenReturn(7L);
        when(book.getId()).thenReturn(20L);

        when(review.getUser()).thenReturn(author);
        when(review.getStatus())
                .thenReturn(ReviewStatus.PUBLISHED);
        when(review.getBook()).thenReturn(book);
        when(review.getRating()).thenReturn((short) 8);
        when(review.getHashtags())
                .thenReturn(Set.of());

        when(reviewRepository.findByIdForUpdate(12L))
                .thenReturn(Optional.of(review));

        when(bookStatsRepository
                .decrementPublishedReviewStats(
                        20L,
                        (short) 8
                ))
                .thenReturn(1);

        service.delete(7L, 12L);

        verifyNoInteractions(
                hashtagStatsRepository
        );

        verify(searchIndexTaskEnqueueService)
                .enqueueHashtagChanges(Set.of());

        verify(eventPublisher).publishEvent(
                new ReviewSearchIndexChangedEvent(
                        12L,
                        20L,
                        7L,
                        Set.of()
                )
        );

        verify(emotionStatsService)
                .refresh(book);
    }

    @Test
    void rejectsUnknownReview() {
        when(reviewRepository.findByIdForUpdate(12L))
                .thenReturn(Optional.empty());

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> service.delete(7L, 12L)
        );

        assertEquals(
                ErrorCode.REVIEW_NOT_FOUND,
                exception.getErrorCode()
        );
    }

    @Test
    void rejectsDeletedReview() {
        Review review = mock(Review.class);

        when(review.getDeletedAt())
                .thenReturn(OffsetDateTime.now());

        when(reviewRepository.findByIdForUpdate(12L))
                .thenReturn(Optional.of(review));

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> service.delete(7L, 12L)
        );

        assertEquals(
                ErrorCode.RESOURCE_DELETED,
                exception.getErrorCode()
        );

        verify(review, never()).delete(any());
    }

    @Test
    void rejectsAnotherUser() {
        User author = mock(User.class);
        Review review = mock(Review.class);

        when(author.getId()).thenReturn(8L);
        when(review.getUser()).thenReturn(author);

        when(reviewRepository.findByIdForUpdate(12L))
                .thenReturn(Optional.of(review));

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> service.delete(7L, 12L)
        );

        assertEquals(
                ErrorCode.FORBIDDEN,
                exception.getErrorCode()
        );

        verify(review, never()).delete(any());
    }

    @Test
    void rejectsBrokenBookStats() {
        User author = mock(User.class);
        Review review = mock(Review.class);
        Book book = mock(Book.class);

        when(author.getId()).thenReturn(7L);
        when(book.getId()).thenReturn(20L);

        when(review.getUser()).thenReturn(author);
        when(review.getStatus())
                .thenReturn(ReviewStatus.PUBLISHED);
        when(review.getBook()).thenReturn(book);
        when(review.getRating()).thenReturn((short) 8);

        when(reviewRepository.findByIdForUpdate(12L))
                .thenReturn(Optional.of(review));

        when(bookStatsRepository
                .decrementPublishedReviewStats(
                        20L,
                        (short) 8
                ))
                .thenReturn(0);

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> service.delete(7L, 12L)
        );

        assertEquals(
                ErrorCode.INTERNAL_ERROR,
                exception.getErrorCode()
        );

        verify(emotionStatsService, never())
                .refresh(any());
    }
}