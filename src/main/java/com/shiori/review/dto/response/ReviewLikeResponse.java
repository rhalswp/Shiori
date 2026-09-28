package com.shiori.review.dto.response;

public record ReviewLikeResponse(
        boolean isLiked,
        int likeCount
) {
}