package com.shiori.notification.repository;

import com.shiori.notification.entity.Notification;
import com.shiori.notification.entity.NotificationTargetType;
import com.shiori.notification.entity.NotificationType;
import com.shiori.user.entity.Gender;
import com.shiori.user.entity.User;
import com.shiori.user.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;

@SpringBootTest
@Transactional
class NotificationRepositoryTest {

    @Autowired
    private NotificationRepository notificationRepository;

    @Autowired
    private UserRepository userRepository;

    @Test
    void findsNotificationsByRecipient() {
        User recipient = saveUser("recipient");
        User actor = saveUser("actor");

        notificationRepository.saveAllAndFlush(
                java.util.List.of(
                        createNotification(
                                recipient,
                                actor,
                                NotificationType.LIKE,
                                NotificationTargetType.REVIEW,
                                1L
                        ),
                        createNotification(
                                recipient,
                                actor,
                                NotificationType.REPLY,
                                NotificationTargetType.COMMENT,
                                2L
                        )
                )
        );

        Page<Notification> result =
                notificationRepository
                        .findByRecipient_IdOrderByCreatedAtDesc(
                                recipient.getId(),
                                PageRequest.of(0, 20)
                        );

        assertEquals(2, result.getTotalElements());
        assertEquals(2, result.getContent().size());
    }

    @Test
    void countsUnreadNotifications() {
        User recipient = saveUser("recipient");
        User actor = saveUser("actor");

        Notification unread =
                createNotification(
                        recipient,
                        actor,
                        NotificationType.COMMENT,
                        NotificationTargetType.REVIEW,
                        1L
                );

        Notification read =
                createNotification(
                        recipient,
                        actor,
                        NotificationType.FOLLOW,
                        NotificationTargetType.USER,
                        2L
                );

        read.markAsRead();

        notificationRepository.saveAllAndFlush(
                java.util.List.of(unread, read)
        );

        long unreadCount =
                notificationRepository
                        .countByRecipient_IdAndReadAtIsNull(
                                recipient.getId()
                        );

        assertEquals(1L, unreadCount);
    }

    @Test
    void marksAllNotificationsAsRead() {
        User recipient = saveUser("recipient");
        User actor = saveUser("actor");

        notificationRepository.saveAllAndFlush(
                java.util.List.of(
                        createNotification(
                                recipient,
                                actor,
                                NotificationType.LIKE,
                                NotificationTargetType.REVIEW,
                                1L
                        ),
                        createNotification(
                                recipient,
                                actor,
                                NotificationType.NEW_REVIEW,
                                NotificationTargetType.REVIEW,
                                2L
                        )
                )
        );

        int updatedCount =
                notificationRepository.markAllAsRead(
                        recipient.getId()
                );

        assertEquals(2, updatedCount);

        long unreadCount =
                notificationRepository
                        .countByRecipient_IdAndReadAtIsNull(
                                recipient.getId()
                        );

        assertEquals(0L, unreadCount);
    }

    private User saveUser(String prefix) {
        String suffix = UUID.randomUUID()
                .toString()
                .replace("-", "")
                .substring(0, 8);

        return userRepository.saveAndFlush(
                User.createLocal(
                        prefix + "-" + suffix + "@example.com",
                        "encoded-password",
                        prefix + "-" + suffix,
                        (short) 2000,
                        Gender.NONE,
                        10
                )
        );
    }

    private Notification createNotification(
            User recipient,
            User actor,
            NotificationType type,
            NotificationTargetType targetType,
            Long targetId
    ) {
        return Notification.create(
                recipient,
                actor,
                type,
                targetType,
                targetId,
                "알림 테스트 메시지"
        );
    }
}