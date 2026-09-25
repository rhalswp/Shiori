package com.shiori.review.service;

import com.shiori.global.exception.BusinessException;
import com.shiori.global.exception.ErrorCode;
import com.shiori.review.entity.Review;
import com.shiori.review.entity.ReviewStatus;
import com.shiori.review.repository.ReviewRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;

@Service
public class ReviewDeleteService {

    private final ReviewRepository reviewRepository;

    public ReviewDeleteService(
            ReviewRepository reviewRepository
    ) {
        this.reviewRepository = reviewRepository;
    }

    /** 작성자 본인의 임시글을 삭제한다. */
    @Transactional
    public void deleteDraft(
            Long userId,
            Long reviewId
    ) {
        Review review = reviewRepository
                .findByIdForUpdate(reviewId)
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

        if (!userId.equals(
                review.getUser().getId()
        )) {
            throw new BusinessException(
                    ErrorCode.FORBIDDEN
            );
        }

        if (review.getStatus() != ReviewStatus.DRAFT) {
            throw new BusinessException(
                    ErrorCode.INVALID_INPUT
            );
        }

        review.delete(
                OffsetDateTime.now(ZoneOffset.UTC)
        );
    }
}