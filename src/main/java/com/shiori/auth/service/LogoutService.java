package com.shiori.auth.service;

import com.shiori.auth.repository.RefreshTokenRepository;
import org.springframework.stereotype.Service;

@Service
public class LogoutService {

    private final RefreshTokenRepository refreshTokenRepository;

    public LogoutService(
            RefreshTokenRepository refreshTokenRepository
    ) {
        this.refreshTokenRepository =
                refreshTokenRepository;
    }

    public void logout(Long userId) {
        refreshTokenRepository.deleteByUserId(userId);
    }
}