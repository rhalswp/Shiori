package com.shiori.review.service;

import com.shiori.global.exception.BusinessException;
import com.shiori.global.exception.ErrorCode;
import com.shiori.review.dto.request.CommentUpdateRequest;
import com.shiori.review.dto.response.CommentUpdateResponse;
import com.shiori.review.entity.Comment;
import com.shiori.review.repository.CommentRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class CommentUpdateService {

    private final CommentRepository commentRepository;

    @Transactional
    public CommentUpdateResponse update(
            Long userId,
            Long commentId,
            CommentUpdateRequest request
    ) {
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

        comment.updateContent(request.content());

        return new CommentUpdateResponse(
                comment.getId(),
                comment.getContent()
        );
    }
}