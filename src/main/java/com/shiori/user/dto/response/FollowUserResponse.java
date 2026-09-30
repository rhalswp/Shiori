package com.shiori.user.dto.response;

public record FollowUserResponse(
        Long id,
        String nickname,
        String profileImageUrl,
        boolean isFollowing
) {
}