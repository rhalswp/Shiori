package com.shiori.review.service;

import com.shiori.global.exception.BusinessException;
import com.shiori.global.exception.ErrorCode;
import com.shiori.notification.service.NotificationEventService;
import com.shiori.review.dto.request.CommentCreateRequest;
import com.shiori.review.dto.response.CommentCreateResponse;
import com.shiori.review.entity.Comment;
import com.shiori.review.entity.Review;
import com.shiori.review.entity.ReviewStatus;
import com.shiori.review.repository.CommentRepository;
import com.shiori.review.repository.ReviewRepository;
import com.shiori.user.entity.User;
import com.shiori.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class CommentCreateService {

    private final UserRepository userRepository;
    private final ReviewRepository reviewRepository;
    private final CommentRepository commentRepository;
    private final NotificationEventService notificationEventService;

    @Transactional
    public CommentCreateResponse create(
            Long userId,
            Long reviewId,
            CommentCreateRequest request
    ) {
        User user = findUser(userId);
        Review review = findReview(reviewId);

        Comment target = findReplyTarget(
                reviewId,
                request.replyToCommentId()
        );

        Comment comment = target == null
                ? Comment.create(
                review,
                user,
                request.content()
        )
                : Comment.reply(
                review,
                user,
                findRootComment(target),
                target.getUser(),
                request.content()
        );

        Comment saved = commentRepository.save(comment);

        int updated = reviewRepository.incrementCommentCount(
                reviewId,
                ReviewStatus.PUBLISHED
        );

        if (updated != 1) {
            throw new BusinessException(
                    ErrorCode.REVIEW_NOT_FOUND
            );
        }

        notifyRecipient(
                userId,
                review,
                target,
                saved
        );

        int commentCount =
                reviewRepository.findCommentCount(
                                reviewId,
                                ReviewStatus.PUBLISHED
                        )
                        .orElseThrow(
                                () -> new BusinessException(
                                        ErrorCode.REVIEW_NOT_FOUND
                                )
                        );

        return new CommentCreateResponse(
                saved.getId(),
                saved.getParent() == null
                        ? null
                        : saved.getParent().getId(),
                commentCount
        );
    }

    private User findUser(Long userId) {
        return userRepository
                .findByIdAndDeletedAtIsNull(userId)
                .orElseThrow(
                        () -> new BusinessException(
                                ErrorCode.USER_NOT_FOUND
                        )
                );
    }

    private Review findReview(Long reviewId) {
        Review review =
                reviewRepository.findByIdForUpdate(reviewId)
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

        if (review.getStatus()
                != ReviewStatus.PUBLISHED) {
            throw new BusinessException(
                    ErrorCode.REVIEW_NOT_FOUND
            );
        }

        return review;
    }

    private Comment findReplyTarget(
            Long reviewId,
            Long replyToCommentId
    ) {
        if (replyToCommentId == null) {
            return null;
        }

        Comment target =
                commentRepository
                        .findByIdForUpdate(
                                replyToCommentId
                        )
                        .orElseThrow(
                                () -> new BusinessException(
                                        ErrorCode.COMMENT_NOT_FOUND
                                )
                        );

        if (!target.getReview()
                .getId()
                .equals(reviewId)) {
            throw new BusinessException(
                    ErrorCode.COMMENT_NOT_FOUND
            );
        }

        return target;
    }

    private Comment findRootComment(Comment target) {
        return target.getParent() == null
                ? target
                : target.getParent();
    }

    private void notifyRecipient(
            Long actorUserId,
            Review review,
            Comment target,
            Comment saved
    ) {
        if (target == null) {
            User owner = review.getUser();

            if (owner.getId().equals(actorUserId)
                    || owner.getDeletedAt() != null) {
                return;
            }

            notificationEventService
                    .createCommentNotification(
                            owner.getId(),
                            actorUserId,
                            review.getId()
                    );

            return;
        }

        User recipient = target.getUser();

        if (recipient.getId().equals(actorUserId)
                || recipient.getDeletedAt() != null) {
            return;
        }

        notificationEventService
                .createReplyNotification(
                        recipient.getId(),
                        actorUserId,
                        saved.getId()
                );
    }
}