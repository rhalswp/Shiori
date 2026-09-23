package com.shiori.global.exception;

import com.shiori.global.response.ApiResponse;
import com.shiori.notification.entity.NotificationSettings;
import com.shiori.user.entity.Gender;
import com.shiori.user.entity.User;
import jakarta.persistence.OptimisticLockException;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import static org.junit.jupiter.api.Assertions.assertEquals;

class GlobalExceptionHandlerTest {

    private final GlobalExceptionHandler handler =
            new GlobalExceptionHandler();

    @Test
    void returnsProfileConflictForUserOptimisticLock() {
        User user = User.createLocal(
                "profile-handler@example.com",
                "encoded-password",
                "profileHandler",
                (short) 2000,
                Gender.NONE,
                10
        );

        ResponseEntity<ApiResponse<Void>> response =
                handler.handleOptimisticLockingFailure(
                        new OptimisticLockException(user)
                );

        assertEquals(
                HttpStatus.CONFLICT,
                response.getStatusCode()
        );

        assertEquals(
                ErrorCode.PROFILE_OPTIMISTIC_LOCK_CONFLICT.getCode(),
                response.getBody().error().code()
        );
    }

    @Test
    void returnsNotificationConflictForNotificationSettingsOptimisticLock() {
        User user = User.createLocal(
                "notification-handler@example.com",
                "encoded-password",
                "notificationHandler",
                (short) 2000,
                Gender.NONE,
                10
        );

        NotificationSettings settings =
                NotificationSettings.createDefault(user);

        ResponseEntity<ApiResponse<Void>> response =
                handler.handleOptimisticLockingFailure(
                        new OptimisticLockException(settings)
                );

        assertEquals(
                HttpStatus.CONFLICT,
                response.getStatusCode()
        );

        assertEquals(
                ErrorCode.OPTIMISTIC_LOCK_CONFLICT.getCode(),
                response.getBody().error().code()
        );
    }
}