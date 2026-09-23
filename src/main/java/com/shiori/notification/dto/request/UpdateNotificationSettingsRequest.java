package com.shiori.notification.dto.request;

public record UpdateNotificationSettingsRequest(
        Boolean likeEnabled,
        Boolean commentEnabled,
        Boolean replyEnabled,
        Boolean followEnabled,
        Boolean newReviewEnabled
) {
}