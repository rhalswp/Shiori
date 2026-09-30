package com.shiori.review.dto.response;

import java.time.OffsetDateTime;
import java.util.List;

public record CommentResponse(
        Long id,
        String content,
        UserInfo author,
        UserInfo replyToUser,
        OffsetDateTime createdAt,
        boolean isMine,
        boolean isDeleted,
        List<CommentResponse> replies
) {

    public record UserInfo(
            Long id,
            String nickname,
            String profileImageUrl
    ) {
    }
}