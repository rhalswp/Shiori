package com.shiori.notification.dto.response;

import com.shiori.notification.entity.Notification;
import com.shiori.notification.entity.NotificationTargetType;
import com.shiori.notification.entity.NotificationType;

import java.time.OffsetDateTime;

public record NotificationResponse(
        Long id,
        NotificationType type,
        NotificationTargetType targetType,
        Long targetId,
        String actorNickname,
        String message,
        boolean read,
        OffsetDateTime createdAt
) {

    public static NotificationResponse from(
            Notification notification
    ) {
        return new NotificationResponse(
                notification.getId(),
                notification.getType(),
                notification.getTargetType(),
                notification.getTargetId(),
                notification.getActor().getNickname(),
                notification.getMessage(),
                notification.isRead(),
                notification.getCreatedAt()
        );
    }
}