package com.shiori.notification.controller;

import com.shiori.global.response.ApiResponse;
import com.shiori.notification.dto.response.NotificationListResponse;
import com.shiori.notification.dto.response.UnreadNotificationCountResponse;
import com.shiori.notification.service.NotificationService;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/users/me/notifications")
public class NotificationController {

    private final NotificationService notificationService;

    public NotificationController(
            NotificationService notificationService
    ) {
        this.notificationService = notificationService;
    }

    @GetMapping
    public ResponseEntity<
            ApiResponse<NotificationListResponse>
            > getNotifications(
            @AuthenticationPrincipal Jwt jwt,
            @PageableDefault(size = 20) Pageable pageable
    ) {
        Long userId = Long.parseLong(jwt.getSubject());

        NotificationListResponse response =
                notificationService.getNotifications(
                        userId,
                        pageable
                );

        return ResponseEntity.ok(
                ApiResponse.success(response)
        );
    }

    @GetMapping("/unread-count")
    public ResponseEntity<
            ApiResponse<UnreadNotificationCountResponse>
            > getUnreadCount(
            @AuthenticationPrincipal Jwt jwt
    ) {
        Long userId = Long.parseLong(jwt.getSubject());

        UnreadNotificationCountResponse response =
                notificationService.getUnreadCount(userId);

        return ResponseEntity.ok(
                ApiResponse.success(response)
        );
    }

    @PatchMapping("/read-all")
    public ResponseEntity<ApiResponse<Void>>
    markAllAsRead(
            @AuthenticationPrincipal Jwt jwt
    ) {
        Long userId = Long.parseLong(jwt.getSubject());

        notificationService.markAllAsRead(userId);

        return ResponseEntity.ok(
                ApiResponse.success(null)
        );
    }
}