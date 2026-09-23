package com.shiori.notification.repository;

import com.shiori.notification.entity.Notification;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

// 알림 목록 조회
// 읽지 않은 알림 개수 조회
// 모든 알림 읽음 처리

public interface NotificationRepository
        extends JpaRepository<Notification, Long> {

    Page<Notification> findByRecipient_IdOrderByCreatedAtDesc(
            Long recipientId,
            Pageable pageable
    );

    long countByRecipient_IdAndReadAtIsNull(
            Long recipientId
    );

    @Modifying
    @Query("""
            update Notification notification
            set notification.readAt = CURRENT_TIMESTAMP
            where notification.recipient.id = :recipientId
              and notification.readAt is null
            """)
    int markAllAsRead(
            @Param("recipientId") Long recipientId
    );
}

