package com.shiori.review.service;

import com.shiori.global.exception.BusinessException;
import com.shiori.global.exception.ErrorCode;
import com.shiori.review.dto.response.CommentListResponse;
import com.shiori.review.dto.response.CommentResponse;
import com.shiori.review.entity.Comment;
import com.shiori.review.entity.Review;
import com.shiori.review.entity.ReviewStatus;
import com.shiori.review.repository.CommentRepository;
import com.shiori.review.repository.ReviewRepository;
import com.shiori.user.entity.User;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

@Service
@RequiredArgsConstructor
public class CommentQueryService {

    private static final String DELETED_CONTENT =
            "삭제된 댓글입니다";

    private final ReviewRepository reviewRepository;
    private final CommentRepository commentRepository;

    @Transactional(readOnly = true)
    public CommentListResponse getComments(
            Long reviewId,
            Long viewerId
    ) {
        validateReview(reviewId);

        List<Comment> comments =
                commentRepository.findAllByReviewId(reviewId);

        Map<Long, List<Comment>> repliesByParent =
                groupReplies(comments);

        List<CommentResponse> content = comments.stream()
                .filter(comment ->
                        comment.getParent() == null
                )
                .filter(comment ->
                        shouldKeepParent(
                                comment,
                                repliesByParent
                        )
                )
                .map(comment ->
                        toParentResponse(
                                comment,
                                viewerId,
                                repliesByParent.getOrDefault(
                                        comment.getId(),
                                        List.of()
                                )
                        )
                )
                .toList();

        return new CommentListResponse(content);
    }

    private void validateReview(Long reviewId) {
        Review review = reviewRepository.findById(reviewId)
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
    }

    private Map<Long, List<Comment>> groupReplies(
            List<Comment> comments
    ) {
        Map<Long, List<Comment>> repliesByParent =
                new HashMap<>();

        for (Comment comment : comments) {
            if (comment.getParent() == null) {
                continue;
            }

            repliesByParent
                    .computeIfAbsent(
                            comment.getParent().getId(),
                            ignored -> new ArrayList<>()
                    )
                    .add(comment);
        }

        return repliesByParent;
    }

    private boolean shouldKeepParent(
            Comment parent,
            Map<Long, List<Comment>> repliesByParent
    ) {
        return parent.getDeletedAt() == null
                || !repliesByParent
                .getOrDefault(
                        parent.getId(),
                        List.of()
                )
                .isEmpty();
    }

    private CommentResponse toParentResponse(
            Comment comment,
            Long viewerId,
            List<Comment> replies
    ) {
        return new CommentResponse(
                comment.getId(),
                visibleContent(comment),
                toUserInfo(comment.getUser()),
                null,
                comment.getCreatedAt(),
                isMine(comment, viewerId),
                comment.getDeletedAt() != null,
                replies.stream()
                        .filter(reply ->
                                reply.getDeletedAt() == null
                        )
                        .map(reply ->
                                toReplyResponse(
                                        reply,
                                        viewerId
                                )
                        )
                        .toList()
        );
    }

    private CommentResponse toReplyResponse(
            Comment comment,
            Long viewerId
    ) {
        return new CommentResponse(
                comment.getId(),
                visibleContent(comment),
                toUserInfo(comment.getUser()),
                toUserInfo(comment.getReplyToUser()),
                comment.getCreatedAt(),
                isMine(comment, viewerId),
                comment.getDeletedAt() != null,
                List.of()
        );
    }

    private CommentResponse.UserInfo toUserInfo(User user) {
        if (user == null) {
            return null;
        }

        boolean deleted = user.getDeletedAt() != null;

        return new CommentResponse.UserInfo(
                user.getId(),
                deleted
                        ? "탈퇴한 사용자"
                        : user.getNickname(),
                deleted
                        ? null
                        : user.getProfileImageUrl()
        );
    }

    private String visibleContent(Comment comment) {
        return comment.getDeletedAt() == null
                ? comment.getContent()
                : DELETED_CONTENT;
    }

    private boolean isMine(
            Comment comment,
            Long viewerId
    ) {
        User author = comment.getUser();

        return viewerId != null
                && author.getDeletedAt() == null
                && Objects.equals(
                author.getId(),
                viewerId
        );
    }
}