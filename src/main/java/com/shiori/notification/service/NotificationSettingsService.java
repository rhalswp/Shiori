package com.shiori.notification.service;

import com.shiori.global.exception.BusinessException;
import com.shiori.global.exception.ErrorCode;
import com.shiori.notification.dto.request.UpdateNotificationSettingsRequest;
import com.shiori.notification.dto.response.NotificationSettingsResponse;
import com.shiori.notification.entity.NotificationSettings;
import com.shiori.notification.repository.NotificationSettingsRepository;
import com.shiori.user.entity.User;
import com.shiori.user.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class NotificationSettingsService {

    private final UserRepository userRepository;
    private final NotificationSettingsRepository notificationSettingsRepository;

    public NotificationSettingsService(
            UserRepository userRepository,
            NotificationSettingsRepository notificationSettingsRepository
    ) {
        this.userRepository = userRepository;
        this.notificationSettingsRepository =
                notificationSettingsRepository;
    }

    @Transactional
    public NotificationSettingsResponse getNotificationSettings(
            String email
    ) {
        User user = findActiveUser(email);
        NotificationSettings settings = findSettings(user);

        return NotificationSettingsResponse.from(settings);
    }

    @Transactional
    public NotificationSettingsResponse updateNotificationSettings(
            String email,
            UpdateNotificationSettingsRequest request
    ) {
        User user = findActiveUser(email);
        NotificationSettings settings = findSettings(user);

        settings.update(
                request.likeEnabled(),
                request.commentEnabled(),
                request.replyEnabled(),
                request.followEnabled(),
                request.newReviewEnabled()
        );

        return NotificationSettingsResponse.from(settings);
    }

    private User findActiveUser(String email) {
        return userRepository
                .findByEmailAndDeletedAtIsNull(email)
                .orElseThrow(
                        () -> new BusinessException(
                                ErrorCode.USER_NOT_FOUND
                        )
                );
    }

    private NotificationSettings findSettings(User user) {
        return notificationSettingsRepository
                .findById(user.getId())
                .orElseGet(
                        () -> notificationSettingsRepository.save(
                                NotificationSettings.createDefault(user)
                        )
                );
    }
}