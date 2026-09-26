package com.shiori.review.dto.response;

public record ReviewBookmarkResponse(
        boolean isBookmarked,
        int bookmarkCount
) {
}