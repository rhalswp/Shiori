package com.shiori.review.service;

import com.shiori.notification.service.NotificationEventService;
import com.shiori.book.entity.Book;
import com.shiori.book.event.BookReportChangedEvent;
import com.shiori.review.dto.response.ReviewLikeResponse;
import com.shiori.review.entity.Review;
import com.shiori.review.entity.ReviewStatus;
import com.shiori.review.repository.ReviewLikeRepository;
import com.shiori.review.repository.ReviewRepository;
import com.shiori.search.entity.SearchDocumentType;
import com.shiori.search.event.SearchIndexTaskRequestedEvent;
import com.shiori.search.service.SearchIndexTaskEnqueueService;
import com.shiori.user.entity.User;
import com.shiori.user.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ReviewLikeServiceTest {

    private static final Long USER_ID = 1L;
    private static final Long OWNER_ID = 2L;
    private static final Long REVIEW_ID = 10L;

    @Mock
    private UserRepository userRepository;

    @Mock
    private ReviewRepository reviewRepository;

    @Mock
    private ReviewLikeRepository likeRepository;

    @Mock
    private NotificationEventService notificationEventService;

    @Mock
    private SearchIndexTaskEnqueueService searchIndexTaskEnqueueService;

    @Mock
    private ApplicationEventPublisher eventPublisher;

    @InjectMocks
    private ReviewLikeService likeService;

    @Test
    void savesLikeAndNotifiesOwner() {
        User user = mock(User.class);
        User owner = mock(User.class);
        Review review = publishedReview();
        Book book = mock(Book.class);
        when(book.getId()).thenReturn(99L);
        when(review.getBook()).thenReturn(book);

        when(owner.getId()).thenReturn(OWNER_ID);
        when(review.getUser()).thenReturn(owner);
        when(review.getId()).thenReturn(REVIEW_ID);

        when(userRepository.findByIdAndDeletedAtIsNull(USER_ID))
                .thenReturn(Optional.of(user));
        when(reviewRepository.findByIdForUpdate(REVIEW_ID))
                .thenReturn(Optional.of(review));
        when(likeRepository.insertIfAbsent(USER_ID, REVIEW_ID))
                .thenReturn(1);
        when(reviewRepository.findLikeCount(REVIEW_ID))
                .thenReturn(Optional.of(3));

        ReviewLikeResponse response =
                likeService.save(USER_ID, REVIEW_ID);

        assertTrue(response.isLiked());
        assertEquals(3, response.likeCount());

        verify(reviewRepository)
                .incrementLikeCount(REVIEW_ID);
        verify(notificationEventService)
                .createLikeNotification(
                        OWNER_ID,
                        USER_ID,
                        REVIEW_ID
                );

        verifyReviewIndexRequested();
        verify(eventPublisher).publishEvent(new BookReportChangedEvent(99L));
    }

    @Test
    void ignoresDuplicateLike() {
        User user = mock(User.class);
        Review review = publishedReview();

        when(userRepository.findByIdAndDeletedAtIsNull(USER_ID))
                .thenReturn(Optional.of(user));
        when(reviewRepository.findByIdForUpdate(REVIEW_ID))
                .thenReturn(Optional.of(review));
        when(likeRepository.insertIfAbsent(USER_ID, REVIEW_ID))
                .thenReturn(0);
        when(reviewRepository.findLikeCount(REVIEW_ID))
                .thenReturn(Optional.of(2));

        ReviewLikeResponse response =
                likeService.save(USER_ID, REVIEW_ID);

        assertTrue(response.isLiked());
        assertEquals(2, response.likeCount());

        verify(reviewRepository, never())
                .incrementLikeCount(REVIEW_ID);
        verifyNoInteractions(
                notificationEventService,
                searchIndexTaskEnqueueService,
                eventPublisher
        );
    }

    @Test
    void skipsNotificationForOwnReview() {
        User user = mock(User.class);
        Review review = publishedReview();

        when(user.getId()).thenReturn(USER_ID);
        when(review.getUser()).thenReturn(user);

        when(userRepository.findByIdAndDeletedAtIsNull(USER_ID))
                .thenReturn(Optional.of(user));
        when(reviewRepository.findByIdForUpdate(REVIEW_ID))
                .thenReturn(Optional.of(review));
        when(likeRepository.insertIfAbsent(USER_ID, REVIEW_ID))
                .thenReturn(1);
        when(reviewRepository.findLikeCount(REVIEW_ID))
                .thenReturn(Optional.of(1));

        ReviewLikeResponse response =
                likeService.save(USER_ID, REVIEW_ID);

        assertTrue(response.isLiked());
        assertEquals(1, response.likeCount());

        verify(reviewRepository)
                .incrementLikeCount(REVIEW_ID);
        verifyNoInteractions(notificationEventService);

        verifyReviewIndexRequested();
    }

    @Test
    void removesLike() {
        User user = mock(User.class);
        Review review = publishedReview();
        Book book = mock(Book.class);
        when(book.getId()).thenReturn(99L);
        when(review.getBook()).thenReturn(book);

        when(userRepository.findByIdAndDeletedAtIsNull(USER_ID))
                .thenReturn(Optional.of(user));
        when(reviewRepository.findByIdForUpdate(REVIEW_ID))
                .thenReturn(Optional.of(review));
        when(likeRepository.deleteByUserIdAndReviewId(
                USER_ID,
                REVIEW_ID
        )).thenReturn(1);
        when(reviewRepository.findLikeCount(REVIEW_ID))
                .thenReturn(Optional.of(1));

        ReviewLikeResponse response =
                likeService.remove(USER_ID, REVIEW_ID);

        assertFalse(response.isLiked());
        assertEquals(1, response.likeCount());

        verify(reviewRepository)
                .decrementLikeCount(REVIEW_ID);
        verifyNoInteractions(notificationEventService);

        verifyReviewIndexRequested();
        verify(eventPublisher).publishEvent(new BookReportChangedEvent(99L));
    }

    @Test
    void ignoresDuplicateRemoval() {
        User user = mock(User.class);
        Review review = publishedReview();

        when(userRepository.findByIdAndDeletedAtIsNull(USER_ID))
                .thenReturn(Optional.of(user));
        when(reviewRepository.findByIdForUpdate(REVIEW_ID))
                .thenReturn(Optional.of(review));
        when(likeRepository.deleteByUserIdAndReviewId(
                USER_ID,
                REVIEW_ID
        )).thenReturn(0);
        when(reviewRepository.findLikeCount(REVIEW_ID))
                .thenReturn(Optional.of(0));

        ReviewLikeResponse response =
                likeService.remove(USER_ID, REVIEW_ID);

        assertFalse(response.isLiked());
        assertEquals(0, response.likeCount());

        verify(reviewRepository, never())
                .decrementLikeCount(REVIEW_ID);
        verifyNoInteractions(
                notificationEventService,
                searchIndexTaskEnqueueService,
                eventPublisher
        );
    }

    private Review publishedReview() {
        Review review = mock(Review.class);

        when(review.getStatus())
                .thenReturn(ReviewStatus.PUBLISHED);
        when(review.getDeletedAt())
                .thenReturn(null);

        return review;
    }

    private void verifyReviewIndexRequested() {
        verify(searchIndexTaskEnqueueService).enqueue(
                SearchDocumentType.REVIEW,
                REVIEW_ID
        );

        verify(eventPublisher).publishEvent(
                new SearchIndexTaskRequestedEvent(
                        SearchDocumentType.REVIEW,
                        REVIEW_ID
                )
        );
    }
}
