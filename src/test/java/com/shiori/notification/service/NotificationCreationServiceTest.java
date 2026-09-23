package com.shiori.notification.service;

import com.shiori.notification.entity.Notification;
import com.shiori.notification.entity.NotificationSettings;
import com.shiori.notification.entity.NotificationTargetType;
import com.shiori.notification.entity.NotificationType;
import com.shiori.notification.repository.NotificationRepository;
import com.shiori.notification.repository.NotificationSettingsRepository;
import com.shiori.user.entity.Gender;
import com.shiori.user.entity.User;
import com.shiori.user.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class NotificationCreationServiceTest {

    private static final Long RECIPIENT_ID = Long.valueOf(1);
    private static final Long ACTOR_ID = Long.valueOf(2);

    @Mock
    private UserRepository userRepository;

    @Mock
    private NotificationRepository notificationRepository;

    @Mock
    private NotificationSettingsRepository
            notificationSettingsRepository;

    @InjectMocks
    private NotificationCreationService
            notificationCreationService;

    private User recipient;
    private User actor;
    private NotificationSettings settings;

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

        settings =
                NotificationSettings.createDefault(recipient);

        when(userRepository.findByIdAndDeletedAtIsNull(
                RECIPIENT_ID
        )).thenReturn(Optional.of(recipient));

        when(userRepository.findByIdAndDeletedAtIsNull(
                ACTOR_ID
        )).thenReturn(Optional.of(actor));

        when(notificationSettingsRepository.findById(any()))
                .thenReturn(Optional.of(settings));
    }

    @Test
    void createsNotificationWhenSettingIsEnabled() {
        notificationCreationService.createIfEnabled(
                RECIPIENT_ID,
                ACTOR_ID,
                NotificationType.REPLY,
                NotificationTargetType.COMMENT,
                Long.valueOf(10),
                "댓글에 답글이 달렸습니다."
        );

        ArgumentCaptor<Notification> captor =
                ArgumentCaptor.forClass(Notification.class);

        verify(notificationRepository)
                .save(captor.capture());

        Notification savedNotification =
                captor.getValue();

        assertEquals(
                NotificationType.REPLY,
                savedNotification.getType()
        );
        assertEquals(
                NotificationTargetType.COMMENT,
                savedNotification.getTargetType()
        );
        assertEquals(
                Long.valueOf(10),
                savedNotification.getTargetId()
        );
        assertEquals(
                "댓글에 답글이 달렸습니다.",
                savedNotification.getMessage()
        );
        assertEquals(
                "recipient",
                savedNotification.getRecipient().getNickname()
        );
        assertEquals(
                "actor",
                savedNotification.getActor().getNickname()
        );
    }

    @Test
    void doesNotCreateNotificationWhenSettingIsDisabled() {
        settings.update(
                null,
                null,
                false,
                null,
                null
        );

        notificationCreationService.createIfEnabled(
                RECIPIENT_ID,
                ACTOR_ID,
                NotificationType.REPLY,
                NotificationTargetType.COMMENT,
                Long.valueOf(10),
                "댓글에 답글이 달렸습니다."
        );

        verify(notificationRepository, never())
                .save(any(Notification.class));
    }

    @ParameterizedTest
    @EnumSource(NotificationType.class)
    void createsAllNotificationTypesWhenEnabled(
            NotificationType type
    ) {
        notificationCreationService.createIfEnabled(
                RECIPIENT_ID,
                ACTOR_ID,
                type,
                targetTypeOf(type),
                Long.valueOf(10),
                "알림 테스트 메시지"
        );

        ArgumentCaptor<Notification> captor =
                ArgumentCaptor.forClass(Notification.class);

        verify(notificationRepository)
                .save(captor.capture());

        assertEquals(
                type,
                captor.getValue().getType()
        );
    }

    private NotificationTargetType targetTypeOf(
            NotificationType type
    ) {
        return switch (type) {
            case LIKE, COMMENT, NEW_REVIEW ->
                    NotificationTargetType.REVIEW;
            case REPLY ->
                    NotificationTargetType.COMMENT;
            case FOLLOW ->
                    NotificationTargetType.USER;
        };
    }
}