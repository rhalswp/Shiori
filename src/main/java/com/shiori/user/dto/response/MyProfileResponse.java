package com.shiori.user.dto.response;

import com.shiori.user.entity.AuthProvider;
import com.shiori.user.entity.Gender;
import com.shiori.user.entity.User;

import java.util.List;

public record MyProfileResponse(
        Long id,
        String email,
        String nickname,
        String profileImageUrl,
        String bio,
        Short birthYear,
        Gender gender,
        Integer monthlyGoal,
        AuthProvider provider,
        List<PreferenceResponse> genres,
        List<PreferenceResponse> emotions,
        Integer followerCount,
        Integer followingCount
) {

    public static MyProfileResponse from(User user) {
        List<PreferenceResponse> genres = user.getGenres()
                .stream()
                .sorted((left, right) -> Integer.compare(
                        left.getDisplayOrder(),
                        right.getDisplayOrder()
                ))
                .map(PreferenceResponse::from)
                .toList();

        List<PreferenceResponse> emotions = user.getEmotions()
                .stream()
                .sorted((left, right) -> Integer.compare(
                        left.getDisplayOrder(),
                        right.getDisplayOrder()
                ))
                .map(PreferenceResponse::from)
                .toList();

        return new MyProfileResponse(
                user.getId(),
                user.getEmail(),
                user.getNickname(),
                user.getProfileImageUrl(),
                user.getBio(),
                user.getBirthYear(),
                user.getGender(),
                user.getMonthlyGoal(),
                user.getProvider(),
                genres,
                emotions,
                user.getFollowerCount(),
                user.getFollowingCount()
        );
    }
}