package com.shiori.review.service;

import com.shiori.global.exception.BusinessException;
import com.shiori.global.exception.ErrorCode;
import com.shiori.review.entity.Review;
import com.shiori.review.entity.ReviewStatus;
import com.shiori.review.repository.ReviewRepository;
import com.shiori.user.entity.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.OffsetDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ReviewDeleteServiceTest {

    private ReviewRepository reviewRepository;
    private ReviewDeleteService service;

    @BeforeEach
    void setUp() {
        reviewRepository = mock(ReviewRepository.class);
        service = new ReviewDeleteService(reviewRepository);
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

        service.deleteDraft(7L, 12L);

        verify(review).delete(
                org.mockito.ArgumentMatchers.any(
                        OffsetDateTime.class
                )
        );
    }

    @Test
    void rejectsUnknownReview() {
        when(reviewRepository.findByIdForUpdate(12L))
                .thenReturn(Optional.empty());

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> service.deleteDraft(7L, 12L)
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
                () -> service.deleteDraft(7L, 12L)
        );

        assertEquals(
                ErrorCode.RESOURCE_DELETED,
                exception.getErrorCode()
        );

        verify(review, never()).delete(
                org.mockito.ArgumentMatchers.any()
        );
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
                () -> service.deleteDraft(7L, 12L)
        );

        assertEquals(
                ErrorCode.FORBIDDEN,
                exception.getErrorCode()
        );

        verify(review, never()).delete(
                org.mockito.ArgumentMatchers.any()
        );
    }

    @Test
    void rejectsPublishedReview() {
        User author = mock(User.class);
        Review review = mock(Review.class);

        when(author.getId()).thenReturn(7L);
        when(review.getUser()).thenReturn(author);
        when(review.getStatus())
                .thenReturn(ReviewStatus.PUBLISHED);

        when(reviewRepository.findByIdForUpdate(12L))
                .thenReturn(Optional.of(review));

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> service.deleteDraft(7L, 12L)
        );

        assertEquals(
                ErrorCode.INVALID_INPUT,
                exception.getErrorCode()
        );

        verify(review, never()).delete(
                org.mockito.ArgumentMatchers.any()
        );
    }
}