package com.shiori.user.dto.response;

import com.shiori.user.entity.User;

public record UserProfileResponse(
        Long id,
        String nickname,
        String profileImageUrl,
        String bio,
        int followerCount,
        int followingCount,
        long reviewCount,
        boolean isFollowing,
        boolean isMe
) {

    public static UserProfileResponse from(
            User user,
            long reviewCount,
            boolean following,
            boolean mine
    ) {
        return new UserProfileResponse(
                user.getId(),
                user.getNickname(),
                user.getProfileImageUrl(),
                user.getBio(),
                user.getFollowerCount(),
                user.getFollowingCount(),
                reviewCount,
                following,
                mine
        );
    }
}