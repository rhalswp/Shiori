package com.shiori.notification.dto.response;

import com.shiori.notification.entity.Notification;
import org.springframework.data.domain.Page;

import java.util.List;

public record NotificationListResponse(
        List<NotificationResponse> notifications,
        int page,
        int size,
        boolean hasNext
) {

    public static NotificationListResponse from(
            Page<Notification> notificationPage
    ) {
        return new NotificationListResponse(
                notificationPage
                        .map(NotificationResponse::from)
                        .getContent(),
                notificationPage.getNumber(),
                notificationPage.getSize(),
                notificationPage.hasNext()
        );
    }
}