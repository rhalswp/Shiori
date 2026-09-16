package com.shiori.auth.dto.response;

public record SignupResponse(
        Long userId,
        String nickname,
        String accessToken
) {
}