package com.shiori.search.dto.response;

public record IntegratedUserSearchItemResponse(
        Long id,
        String nickname,
        String profileImageUrl,
        int followerCount,
        int reviewViewCount
) {
}