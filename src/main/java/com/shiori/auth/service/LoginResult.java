package com.shiori.auth.service;

import com.shiori.auth.dto.response.LoginResponse;

public record LoginResult(
        LoginResponse response,
        String refreshToken
) {
}