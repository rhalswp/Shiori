package com.shiori.review.dto.response;

public record CommentCreateResponse(
        Long id,
        Long parentId,
        int commentCount
) {
}