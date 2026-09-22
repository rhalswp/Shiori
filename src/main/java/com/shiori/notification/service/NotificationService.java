package com.shiori.notification.service;

import com.shiori.global.exception.BusinessException;
import com.shiori.global.exception.ErrorCode;
import com.shiori.notification.dto.response.NotificationListResponse;
import com.shiori.notification.dto.response.UnreadNotificationCountResponse;
import com.shiori.notification.repository.NotificationRepository;
import com.shiori.user.entity.User;
import com.shiori.user.repository.UserRepository;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class NotificationService {

    private final UserRepository userRepository;
    private final NotificationRepository notificationRepository;

    public NotificationService(
            UserRepository userRepository,
            NotificationRepository notificationRepository
    ) {
        this.userRepository = userRepository;
        this.notificationRepository = notificationRepository;
    }

    public NotificationListResponse getNotifications(
            Long userId,
            Pageable pageable
    ) {
        findActiveUser(userId);

        return NotificationListResponse.from(
                notificationRepository
                        .findByRecipient_IdOrderByCreatedAtDesc(
                                userId,
                                pageable
                        )
        );
    }

    public UnreadNotificationCountResponse getUnreadCount(
            Long userId
    ) {
        findActiveUser(userId);

        long unreadCount =
                notificationRepository
                        .countByRecipient_IdAndReadAtIsNull(userId);

        return new UnreadNotificationCountResponse(
                unreadCount
        );
    }

    @Transactional
    public void markAllAsRead(Long userId) {
        findActiveUser(userId);
        notificationRepository.markAllAsRead(userId);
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
}