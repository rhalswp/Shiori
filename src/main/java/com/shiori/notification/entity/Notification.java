package com.shiori.notification.entity;

import com.shiori.user.entity.User;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Objects;

@Getter
@Entity
@Table(name = "notifications")
public class Notification {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "recipient_user_id", nullable = false)
    private User recipient; // 알림을 받을 사용자

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "actor_user_id", nullable = false)
    private User actor;  // 알림을 발생시킨 사용자

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private NotificationType type; // LIKE, COMMENT, REPLY, FOLLOW, NEW_REVIEW

    @Enumerated(EnumType.STRING)
    @Column(name = "target_type", nullable = false, length = 20)
    private NotificationTargetType targetType;

    @Column(name = "target_id", nullable = false)
    private Long targetId; // 클릭 시 이동할 대상 ID

    @Column(nullable = false, length = 300)
    private String message; // 알림 문구

    @Column(name = "read_at")
    private OffsetDateTime readAt; // 읽음 처리 시각

    @Column(name = "created_at", nullable = false, updatable = false)
    private OffsetDateTime createdAt;

    protected Notification() {
    }

    private Notification(
            User recipient,
            User actor,
            NotificationType type,
            NotificationTargetType targetType,
            Long targetId,
            String message
    ) {
        this.recipient = Objects.requireNonNull(recipient);
        this.actor = Objects.requireNonNull(actor);
        this.type = Objects.requireNonNull(type);
        this.targetType = Objects.requireNonNull(targetType);
        this.targetId = Objects.requireNonNull(targetId);
        this.message = Objects.requireNonNull(message);
    }

    public static Notification create(
            User recipient,
            User actor,
            NotificationType type,
            NotificationTargetType targetType,
            Long targetId,
            String message
    ) {
        return new Notification(
                recipient,
                actor,
                type,
                targetType,
                targetId,
                message
        );
    }

    public boolean isRead() {
        return readAt != null;
    }

    public void markAsRead() {
        this.readAt = OffsetDateTime.now(ZoneOffset.UTC);
    }

    @PrePersist
    private void prePersist() {
        if (createdAt == null) {
            createdAt = OffsetDateTime.now(ZoneOffset.UTC);
        }
    }
}