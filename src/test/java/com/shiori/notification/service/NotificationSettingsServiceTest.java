package com.shiori.notification.service;

import com.shiori.global.exception.BusinessException;
import com.shiori.notification.dto.request.UpdateNotificationSettingsRequest;
import com.shiori.notification.dto.response.NotificationSettingsResponse;
import com.shiori.notification.entity.NotificationSettings;
import com.shiori.notification.repository.NotificationSettingsRepository;
import com.shiori.user.entity.User;
import com.shiori.user.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class NotificationSettingsServiceTest {

    private static final Long USER_ID = 1L;

    @Mock
    private UserRepository userRepository;

    @Mock
    private NotificationSettingsRepository
            notificationSettingsRepository;

    @Mock
    private User user;

    @InjectMocks
    private NotificationSettingsService notificationSettingsService;

    @Test
    void getsNotificationSettingsByUserId() {
        NotificationSettings settings =
                NotificationSettings.createDefault(user);

        when(userRepository.findByIdAndDeletedAtIsNull(USER_ID))
                .thenReturn(Optional.of(user));

        when(user.getId())
                .thenReturn(USER_ID);

        when(notificationSettingsRepository.findById(USER_ID))
                .thenReturn(Optional.of(settings));

        NotificationSettingsResponse response =
                notificationSettingsService.getNotificationSettings(
                        USER_ID
                );

        assertTrue(response.likeEnabled());
        assertTrue(response.commentEnabled());
        assertTrue(response.replyEnabled());
        assertTrue(response.followEnabled());
        assertTrue(response.newReviewEnabled());

        verify(userRepository)
                .findByIdAndDeletedAtIsNull(USER_ID);

        verify(userRepository, never())
                .findByEmailAndDeletedAtIsNull(
                        org.mockito.ArgumentMatchers.anyString()
                );
    }

    @Test
    void updatesNotificationSettingsByUserId() {
        NotificationSettings settings =
                NotificationSettings.createDefault(user);

        when(userRepository.findByIdAndDeletedAtIsNull(USER_ID))
                .thenReturn(Optional.of(user));

        when(user.getId())
                .thenReturn(USER_ID);

        when(notificationSettingsRepository.findById(USER_ID))
                .thenReturn(Optional.of(settings));

        UpdateNotificationSettingsRequest request =
                new UpdateNotificationSettingsRequest(
                        false,
                        false,
                        true,
                        false,
                        true
                );

        NotificationSettingsResponse response =
                notificationSettingsService.updateNotificationSettings(
                        USER_ID,
                        request
                );

        assertFalse(response.likeEnabled());
        assertFalse(response.commentEnabled());
        assertTrue(response.replyEnabled());
        assertFalse(response.followEnabled());
        assertTrue(response.newReviewEnabled());

        verify(userRepository)
                .findByIdAndDeletedAtIsNull(USER_ID);
    }

    @Test
    void keepsExistingSettingsWhenRequestValueIsNull() {
        NotificationSettings settings =
                NotificationSettings.createDefault(user);

        when(userRepository.findByIdAndDeletedAtIsNull(USER_ID))
                .thenReturn(Optional.of(user));

        when(user.getId())
                .thenReturn(USER_ID);

        when(notificationSettingsRepository.findById(USER_ID))
                .thenReturn(Optional.of(settings));

        UpdateNotificationSettingsRequest request =
                new UpdateNotificationSettingsRequest(
                        false,
                        null,
                        null,
                        null,
                        null
                );

        NotificationSettingsResponse response =
                notificationSettingsService.updateNotificationSettings(
                        USER_ID,
                        request
                );

        assertFalse(response.likeEnabled());
        assertTrue(response.commentEnabled());
        assertTrue(response.replyEnabled());
        assertTrue(response.followEnabled());
        assertTrue(response.newReviewEnabled());
    }

    @Test
    void throwsExceptionWhenUserDoesNotExist() {
        when(userRepository.findByIdAndDeletedAtIsNull(USER_ID))
                .thenReturn(Optional.empty());

        assertThrows(
                BusinessException.class,
                () -> notificationSettingsService
                        .getNotificationSettings(USER_ID)
        );

        verify(notificationSettingsRepository, never())
                .findById(USER_ID);
    }

    @Test
    void createsDefaultSettingsWhenSettingsDoNotExist() {
        NotificationSettings defaultSettings =
                NotificationSettings.createDefault(user);

        when(userRepository.findByIdAndDeletedAtIsNull(USER_ID))
                .thenReturn(Optional.of(user));

        when(user.getId())
                .thenReturn(USER_ID);

        when(notificationSettingsRepository.findById(USER_ID))
                .thenReturn(Optional.empty());

        when(notificationSettingsRepository.save(
                org.mockito.ArgumentMatchers.any(
                        NotificationSettings.class
                )
        )).thenReturn(defaultSettings);

        NotificationSettingsResponse response =
                notificationSettingsService.getNotificationSettings(
                        USER_ID
                );

        assertEquals(true, response.likeEnabled());

        verify(notificationSettingsRepository)
                .findById(USER_ID);

        verify(notificationSettingsRepository)
                .save(
                        org.mockito.ArgumentMatchers.any(
                                NotificationSettings.class
                        )
                );
    }
}