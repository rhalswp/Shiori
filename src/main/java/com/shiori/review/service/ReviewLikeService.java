package com.shiori.review.service;

import com.shiori.global.exception.BusinessException;
import com.shiori.global.exception.ErrorCode;
import com.shiori.notification.service.NotificationEventService;
import com.shiori.review.dto.response.ReviewLikeResponse;
import com.shiori.review.entity.Review;
import com.shiori.book.event.BookReportChangedEvent;
import com.shiori.review.entity.ReviewStatus;
import com.shiori.review.repository.ReviewLikeRepository;
import com.shiori.review.repository.ReviewRepository;
import com.shiori.search.entity.SearchDocumentType;
import com.shiori.search.event.SearchIndexTaskRequestedEvent;
import com.shiori.search.service.SearchIndexTaskEnqueueService;
import com.shiori.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class ReviewLikeService {

    private final UserRepository userRepository;
    private final ReviewRepository reviewRepository;
    private final ReviewLikeRepository likeRepository;
    private final NotificationEventService notificationEventService;
    private final SearchIndexTaskEnqueueService searchIndexTaskEnqueueService;
    private final ApplicationEventPublisher eventPublisher;

    @Transactional
    public ReviewLikeResponse save(
            Long userId,
            Long reviewId
    ) {
        validateUser(userId);

        Review review = findReview(reviewId);

        int inserted = likeRepository.insertIfAbsent(
                userId,
                reviewId
        );

        if (inserted == 1) {
            reviewRepository.incrementLikeCount(reviewId);
            notifyReviewOwner(userId, review);
            requestReviewIndex(reviewId);
            invalidateBookReport(review);
        }

        return response(reviewId, true);
    }

    @Transactional
    public ReviewLikeResponse remove(
            Long userId,
            Long reviewId
    ) {
        validateUser(userId);

        Review review = findReview(reviewId);

        int deleted = likeRepository.deleteByUserIdAndReviewId(
                userId,
                reviewId
        );

        if (deleted == 1) {
            reviewRepository.decrementLikeCount(reviewId);
            requestReviewIndex(reviewId);
            invalidateBookReport(review);
        }

        return response(reviewId, false);
    }

    private void invalidateBookReport(Review review) {
        if (review.getBook() != null) {
            eventPublisher.publishEvent(new BookReportChangedEvent(review.getBook().getId()));
        }
    }

    private void validateUser(Long userId) {
        userRepository.findByIdAndDeletedAtIsNull(userId)
                .orElseThrow(
                        () -> new BusinessException(
                                ErrorCode.USER_NOT_FOUND
                        )
                );
    }

    private Review findReview(Long reviewId) {
        Review review = reviewRepository.findByIdForUpdate(reviewId)
                .orElseThrow(
                        () -> new BusinessException(
                                ErrorCode.REVIEW_NOT_FOUND
                        )
                );

        if (review.getDeletedAt() != null) {
            throw new BusinessException(
                    ErrorCode.RESOURCE_DELETED
            );
        }

        if (review.getStatus() != ReviewStatus.PUBLISHED) {
            throw new BusinessException(
                    ErrorCode.REVIEW_NOT_FOUND
            );
        }

        return review;
    }

    private void notifyReviewOwner(
            Long actorUserId,
            Review review
    ) {
        Long ownerId = review.getUser().getId();

        if (ownerId.equals(actorUserId)
                || review.getUser().getDeletedAt() != null) {
            return;
        }

        notificationEventService.createLikeNotification(
                ownerId,
                actorUserId,
                review.getId()
        );
    }

    private void requestReviewIndex(Long reviewId) {
        searchIndexTaskEnqueueService.enqueue(
                SearchDocumentType.REVIEW,
                reviewId
        );

        eventPublisher.publishEvent(
                new SearchIndexTaskRequestedEvent(
                        SearchDocumentType.REVIEW,
                        reviewId
                )
        );
    }

    private ReviewLikeResponse response(
            Long reviewId,
            boolean liked
    ) {
        int count = reviewRepository.findLikeCount(reviewId)
                .orElseThrow(
                        () -> new BusinessException(
                                ErrorCode.REVIEW_NOT_FOUND
                        )
                );

        return new ReviewLikeResponse(
                liked,
                count
        );
    }
}
