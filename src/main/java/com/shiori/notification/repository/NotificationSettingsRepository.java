package com.shiori.notification.repository;

import com.shiori.notification.entity.NotificationSettings;
import org.springframework.data.jpa.repository.JpaRepository;

public interface NotificationSettingsRepository
        extends JpaRepository<NotificationSettings, Long> {
}