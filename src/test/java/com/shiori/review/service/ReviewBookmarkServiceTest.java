package com.shiori.review.service;

import com.shiori.global.exception.BusinessException;
import com.shiori.global.exception.ErrorCode;
import com.shiori.review.dto.response.ReviewBookmarkResponse;
import com.shiori.review.entity.Review;
import com.shiori.review.entity.ReviewStatus;
import com.shiori.review.repository.ReviewBookmarkRepository;
import com.shiori.review.repository.ReviewRepository;
import com.shiori.user.entity.User;
import com.shiori.user.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.OffsetDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ReviewBookmarkServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private ReviewRepository reviewRepository;

    @Mock
    private ReviewBookmarkRepository bookmarkRepository;

    @InjectMocks
    private ReviewBookmarkService bookmarkService;

    @Test
    void savesBookmark() {
        Review review = publishedReview();

        when(bookmarkRepository.insertIfAbsent(1L, 10L))
                .thenReturn(1);
        when(reviewRepository.incrementBookmarkCount(10L))
                .thenReturn(1);
        when(reviewRepository.findBookmarkCount(10L))
                .thenReturn(Optional.of(3));

        ReviewBookmarkResponse response =
                bookmarkService.save(1L, 10L);

        assertTrue(response.isBookmarked());
        assertEquals(3, response.bookmarkCount());

        verify(reviewRepository)
                .incrementBookmarkCount(10L);
    }

    @Test
    void ignoresDuplicateSave() {
        publishedReview();

        when(bookmarkRepository.insertIfAbsent(1L, 10L))
                .thenReturn(0);
        when(reviewRepository.findBookmarkCount(10L))
                .thenReturn(Optional.of(3));

        ReviewBookmarkResponse response =
                bookmarkService.save(1L, 10L);

        assertTrue(response.isBookmarked());
        assertEquals(3, response.bookmarkCount());

        verify(reviewRepository, never())
                .incrementBookmarkCount(10L);
    }

    @Test
    void removesBookmark() {
        publishedReview();

        when(bookmarkRepository.deleteByUserIdAndReviewId(
                1L,
                10L
        )).thenReturn(1);

        when(reviewRepository.decrementBookmarkCount(10L))
                .thenReturn(1);
        when(reviewRepository.findBookmarkCount(10L))
                .thenReturn(Optional.of(2));

        ReviewBookmarkResponse response =
                bookmarkService.remove(1L, 10L);

        assertFalse(response.isBookmarked());
        assertEquals(2, response.bookmarkCount());

        verify(reviewRepository)
                .decrementBookmarkCount(10L);
    }

    @Test
    void ignoresDuplicateRemove() {
        publishedReview();

        when(bookmarkRepository.deleteByUserIdAndReviewId(
                1L,
                10L
        )).thenReturn(0);

        when(reviewRepository.findBookmarkCount(10L))
                .thenReturn(Optional.of(0));

        ReviewBookmarkResponse response =
                bookmarkService.remove(1L, 10L);

        assertFalse(response.isBookmarked());
        assertEquals(0, response.bookmarkCount());

        verify(reviewRepository, never())
                .decrementBookmarkCount(10L);
    }

    @Test
    void rejectsDraft() {
        activeUser();

        Review review = mock(Review.class);

        when(reviewRepository.findByIdForUpdate(10L))
                .thenReturn(Optional.of(review));
        when(review.getDeletedAt())
                .thenReturn(null);
        when(review.getStatus())
                .thenReturn(ReviewStatus.DRAFT);

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> bookmarkService.save(1L, 10L)
        );

        assertEquals(
                ErrorCode.REVIEW_NOT_FOUND,
                exception.getErrorCode()
        );

        verify(bookmarkRepository, never())
                .insertIfAbsent(1L, 10L);
    }

    @Test
    void rejectsDeletedReview() {
        activeUser();

        Review review = mock(Review.class);

        when(reviewRepository.findByIdForUpdate(10L))
                .thenReturn(Optional.of(review));
        when(review.getDeletedAt())
                .thenReturn(OffsetDateTime.now());

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> bookmarkService.save(1L, 10L)
        );

        assertEquals(
                ErrorCode.RESOURCE_DELETED,
                exception.getErrorCode()
        );

        verify(bookmarkRepository, never())
                .insertIfAbsent(1L, 10L);
    }

    @Test
    void rejectsUnknownUser() {
        when(userRepository.findByIdAndDeletedAtIsNull(1L))
                .thenReturn(Optional.empty());

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> bookmarkService.save(1L, 10L)
        );

        assertEquals(
                ErrorCode.USER_NOT_FOUND,
                exception.getErrorCode()
        );

        verify(reviewRepository, never())
                .findByIdForUpdate(10L);
    }

    private Review publishedReview() {
        activeUser();

        Review review = mock(Review.class);

        when(reviewRepository.findByIdForUpdate(10L))
                .thenReturn(Optional.of(review));
        when(review.getDeletedAt())
                .thenReturn(null);
        when(review.getStatus())
                .thenReturn(ReviewStatus.PUBLISHED);

        return review;
    }

    private void activeUser() {
        when(userRepository.findByIdAndDeletedAtIsNull(1L))
                .thenReturn(Optional.of(mock(User.class)));
    }
}