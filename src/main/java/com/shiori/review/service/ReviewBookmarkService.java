package com.shiori.review.service;

import com.shiori.global.exception.BusinessException;
import com.shiori.global.exception.ErrorCode;
import com.shiori.review.dto.response.ReviewBookmarkResponse;
import com.shiori.review.entity.Review;
import com.shiori.review.entity.ReviewStatus;
import com.shiori.review.repository.ReviewBookmarkRepository;
import com.shiori.review.repository.ReviewRepository;
import com.shiori.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class ReviewBookmarkService {

    private final UserRepository userRepository;
    private final ReviewRepository reviewRepository;
    private final ReviewBookmarkRepository bookmarkRepository;

    @Transactional
    public ReviewBookmarkResponse save(
            Long userId,
            Long reviewId
    ) {
        validateUser(userId);

        Review review = findReview(reviewId);

        int inserted = bookmarkRepository.insertIfAbsent(
                userId,
                reviewId
        );

        if (inserted == 1) {
            reviewRepository.incrementBookmarkCount(reviewId);
        }

        return response(reviewId, true);
    }

    @Transactional
    public ReviewBookmarkResponse remove(
            Long userId,
            Long reviewId
    ) {
        validateUser(userId);

        Review review = findReview(reviewId);

        int deleted = bookmarkRepository.deleteByUserIdAndReviewId(
                userId,
                reviewId
        );

        if (deleted == 1) {
            reviewRepository.decrementBookmarkCount(reviewId);
        }

        return response(reviewId, false);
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

    private ReviewBookmarkResponse response(
            Long reviewId,
            boolean bookmarked
    ) {
        int count = reviewRepository.findBookmarkCount(reviewId)
                .orElseThrow(
                        () -> new BusinessException(
                                ErrorCode.REVIEW_NOT_FOUND
                        )
                );

        return new ReviewBookmarkResponse(
                bookmarked,
                count
        );
    }
}