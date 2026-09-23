package com.shiori.notification.dto.response;

import com.shiori.notification.entity.NotificationSettings;

public record NotificationSettingsResponse(
        boolean likeEnabled,
        boolean commentEnabled,
        boolean replyEnabled,
        boolean followEnabled,
        boolean newReviewEnabled
) {

    public static NotificationSettingsResponse from(
            NotificationSettings settings
    ) {
        return new NotificationSettingsResponse(
                settings.isLikeEnabled(),
                settings.isCommentEnabled(),
                settings.isReplyEnabled(),
                settings.isFollowEnabled(),
                settings.isNewReviewEnabled()
        );
    }
}