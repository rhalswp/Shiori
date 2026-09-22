package com.shiori.notification.service;

import com.shiori.notification.dto.response.NotificationListResponse;
import com.shiori.notification.dto.response.UnreadNotificationCountResponse;
import com.shiori.notification.entity.Notification;
import com.shiori.notification.entity.NotificationTargetType;
import com.shiori.notification.entity.NotificationType;
import com.shiori.notification.repository.NotificationRepository;
import com.shiori.user.entity.Gender;
import com.shiori.user.entity.User;
import com.shiori.user.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class NotificationServiceTest {

    private static final Long USER_ID = Long.valueOf(1);

    @Mock
    private UserRepository userRepository;

    @Mock
    private NotificationRepository notificationRepository;

    @InjectMocks
    private NotificationService notificationService;

    private User recipient;
    private User actor;

    @BeforeEach
    void setUp() {
        recipient = User.createLocal(
                "recipient@example.com",
                "encoded-password",
                "recipient",
                (short) 2000,
                Gender.NONE,
                10
        );

        actor = User.createLocal(
                "actor@example.com",
                "encoded-password",
                "actor",
                (short) 2000,
                Gender.NONE,
                10
        );

        when(userRepository.findByIdAndDeletedAtIsNull(USER_ID))
                .thenReturn(Optional.of(recipient));
    }

    @Test
    void getsNotificationsByUserId() {
        Pageable pageable = PageRequest.of(0, 20);

        Notification notification = Notification.create(
                recipient,
                actor,
                NotificationType.REPLY,
                NotificationTargetType.COMMENT,
                Long.valueOf(10),
                "actor님이 회원님의 댓글에 답글을 남겼습니다."
        );

        when(notificationRepository
                .findByRecipient_IdOrderByCreatedAtDesc(
                        USER_ID,
                        pageable
                ))
                .thenReturn(
                        new PageImpl<>(
                                List.of(notification),
                                pageable,
                                1
                        )
                );

        NotificationListResponse response =
                notificationService.getNotifications(
                        USER_ID,
                        pageable
                );

        assertEquals(1, response.notifications().size());
        assertEquals(
                NotificationType.REPLY,
                response.notifications().get(0).type()
        );
        assertEquals(
                NotificationTargetType.COMMENT,
                response.notifications().get(0).targetType()
        );
        assertEquals(
                Long.valueOf(10),
                response.notifications().get(0).targetId()
        );
        assertEquals(
                "actor",
                response.notifications().get(0).actorNickname()
        );
        assertFalse(
                response.notifications().get(0).read()
        );
        assertEquals(0, response.page());
        assertEquals(20, response.size());
        assertFalse(response.hasNext());

        verify(userRepository)
                .findByIdAndDeletedAtIsNull(USER_ID);

        verify(notificationRepository)
                .findByRecipient_IdOrderByCreatedAtDesc(
                        USER_ID,
                        pageable
                );
    }

    @Test
    void getsUnreadNotificationCountByUserId() {
        when(notificationRepository
                .countByRecipient_IdAndReadAtIsNull(USER_ID))
                .thenReturn(3L);

        UnreadNotificationCountResponse response =
                notificationService.getUnreadCount(USER_ID);

        assertEquals(3L, response.unreadCount());

        verify(notificationRepository)
                .countByRecipient_IdAndReadAtIsNull(USER_ID);
    }

    @Test
    void marksAllNotificationsAsReadByUserId() {
        when(notificationRepository.markAllAsRead(USER_ID))
                .thenReturn(2);

        notificationService.markAllAsRead(USER_ID);

        verify(userRepository)
                .findByIdAndDeletedAtIsNull(USER_ID);

        verify(notificationRepository)
                .markAllAsRead(USER_ID);
    }
}