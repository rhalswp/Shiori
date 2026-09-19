package com.shiori.auth.dto.response;

public record LoginResponse(
        String accessToken,
        UserInfo user
) {

    public record UserInfo(
            Long id,
            String nickname,
            String profileImageUrl
    ) {
    }
}