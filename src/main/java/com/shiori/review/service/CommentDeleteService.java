package com.shiori.review.service;

import com.shiori.global.exception.BusinessException;
import com.shiori.global.exception.ErrorCode;
import com.shiori.review.entity.Comment;
import com.shiori.review.entity.Review;
import com.shiori.review.entity.ReviewStatus;
import com.shiori.review.repository.CommentRepository;
import com.shiori.review.repository.ReviewRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class CommentDeleteService {

    private final CommentRepository commentRepository;
    private final ReviewRepository reviewRepository;

    @Transactional
    public void delete(
            Long userId,
            Long commentId
    ) {
        Long reviewId = commentRepository
                .findReviewIdById(commentId)
                .orElseThrow(
                        () -> new BusinessException(
                                ErrorCode.COMMENT_NOT_FOUND
                        )
                );

        Review review = reviewRepository
                .findByIdForUpdate(reviewId)
                .orElseThrow(
                        () -> new BusinessException(
                                ErrorCode.REVIEW_NOT_FOUND
                        )
                );

        Comment comment = commentRepository
                .findAnyByIdForUpdate(commentId)
                .orElseThrow(
                        () -> new BusinessException(
                                ErrorCode.COMMENT_NOT_FOUND
                        )
                );

        if (comment.getDeletedAt() != null) {
            throw new BusinessException(
                    ErrorCode.RESOURCE_DELETED
            );
        }

        if (!comment.getUser().getId().equals(userId)) {
            throw new BusinessException(
                    ErrorCode.FORBIDDEN
            );
        }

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

        comment.delete();

        reviewRepository.decrementCommentCount(
                reviewId,
                ReviewStatus.PUBLISHED
        );
    }
}