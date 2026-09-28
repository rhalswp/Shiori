package com.shiori.user.dto.response;

public record FollowResponse(
        boolean isFollowing,
        int followerCount
) {
}