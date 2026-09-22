package com.shiori.notification.controller;

import com.shiori.global.response.ApiResponse;
import com.shiori.notification.dto.request.UpdateNotificationSettingsRequest;
import com.shiori.notification.dto.response.NotificationSettingsResponse;
import com.shiori.notification.service.NotificationSettingsService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/users/me/notification-settings")
public class NotificationSettingsController {

    private final NotificationSettingsService notificationSettingsService;

    public NotificationSettingsController(
            NotificationSettingsService notificationSettingsService
    ) {
        this.notificationSettingsService =
                notificationSettingsService;
    }

    @GetMapping
    public ResponseEntity<
            ApiResponse<NotificationSettingsResponse>
            > getNotificationSettings(
            @AuthenticationPrincipal Jwt jwt
    ) {
        NotificationSettingsResponse response =
                notificationSettingsService.getNotificationSettings(
                        jwt.getSubject()
                );

        return ResponseEntity.ok(
                ApiResponse.success(response)
        );
    }

    @PatchMapping
    public ResponseEntity<
            ApiResponse<NotificationSettingsResponse>
            > updateNotificationSettings(
            @AuthenticationPrincipal Jwt jwt,
            @RequestBody UpdateNotificationSettingsRequest request
    ) {
        NotificationSettingsResponse response =
                notificationSettingsService.updateNotificationSettings(
                        jwt.getSubject(),
                        request
                );

        return ResponseEntity.ok(
                ApiResponse.success(response)
        );
    }
}