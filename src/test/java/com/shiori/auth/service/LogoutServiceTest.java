package com.shiori.auth.service;

import com.shiori.auth.repository.RefreshTokenRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class LogoutServiceTest {

    @Mock
    private RefreshTokenRepository refreshTokenRepository;

    @Test
    void deletesRefreshTokenForUser() {
        LogoutService logoutService =
                new LogoutService(
                        refreshTokenRepository
                );

        logoutService.logout(12L);

        verify(refreshTokenRepository)
                .deleteByUserId(12L);
    }
}