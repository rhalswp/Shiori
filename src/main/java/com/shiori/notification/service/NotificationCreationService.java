package com.shiori.notification.service;

import com.shiori.global.exception.BusinessException;
import com.shiori.global.exception.ErrorCode;
import com.shiori.notification.entity.Notification;
import com.shiori.notification.entity.NotificationSettings;
import com.shiori.notification.entity.NotificationTargetType;
import com.shiori.notification.entity.NotificationType;
import com.shiori.notification.repository.NotificationRepository;
import com.shiori.notification.repository.NotificationSettingsRepository;
import com.shiori.user.entity.User;
import com.shiori.user.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

// 수신 사용자 확인
// 발생 사용자 확인
// 수신자의 알림 설정 확인
// 해당 설정이 ON일 때만 알림 저장

@Service
@Transactional(readOnly = true)
public class NotificationCreationService {

    private final UserRepository userRepository;
    private final NotificationRepository notificationRepository;
    private final NotificationSettingsRepository
            notificationSettingsRepository;

    public NotificationCreationService(
            UserRepository userRepository,
            NotificationRepository notificationRepository,
            NotificationSettingsRepository notificationSettingsRepository
    ) {
        this.userRepository = userRepository;
        this.notificationRepository = notificationRepository;
        this.notificationSettingsRepository =
                notificationSettingsRepository;
    }

    @Transactional
    public void createIfEnabled(
            Long recipientUserId,
            Long actorUserId,
            NotificationType type,
            NotificationTargetType targetType,
            Long targetId,
            String message
    ) {
        User recipient = findActiveUser(recipientUserId);
        User actor = findActiveUser(actorUserId);

        NotificationSettings settings =
                findNotificationSettings(recipient);

        if (!isEnabled(settings, type)) {
            return;
        }

        notificationRepository.save(
                Notification.create(
                        recipient,
                        actor,
                        type,
                        targetType,
                        targetId,
                        message
                )
        );
    }

    private User findActiveUser(Long userId) {
        return userRepository
                .findByIdAndDeletedAtIsNull(userId)
                .orElseThrow(
                        () -> new BusinessException(
                                ErrorCode.USER_NOT_FOUND
                        )
                );
    }

    private NotificationSettings findNotificationSettings(
            User user
    ) {
        return notificationSettingsRepository
                .findById(user.getId())
                .orElseGet(
                        () -> notificationSettingsRepository.save(
                                NotificationSettings.createDefault(user)
                        )
                );
    }

    private boolean isEnabled(
            NotificationSettings settings,
            NotificationType type
    ) {
        return switch (type) {
            case LIKE -> settings.isLikeEnabled();
            case COMMENT -> settings.isCommentEnabled();
            case REPLY -> settings.isReplyEnabled();
            case FOLLOW -> settings.isFollowEnabled();
            case NEW_REVIEW -> settings.isNewReviewEnabled();
        };
    }
}