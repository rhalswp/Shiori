package com.shiori.review.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.OffsetDateTime;

@Getter
@Entity
@Table(name = "image_cleanup_tasks")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class ImageCleanupTask {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(
            name = "image_url",
            nullable = false,
            length = 500
    )
    private String imageUrl;

    @Column(
            name = "attempt_count",
            nullable = false
    )
    private int attemptCount;

    @Column(
            name = "next_attempt_at",
            nullable = false
    )
    private OffsetDateTime nextAttemptAt;

    @Column(
            name = "last_error",
            length = 500
    )
    private String lastError;

    @Column(
            name = "created_at",
            nullable = false,
            updatable = false
    )
    private OffsetDateTime createdAt;

    @Column(
            name = "updated_at",
            nullable = false
    )
    private OffsetDateTime updatedAt;
    public void reschedule(
            String lastError,
            OffsetDateTime nextAttemptAt
    ) {
        this.attemptCount++;
        this.lastError = lastError;
        this.nextAttemptAt = nextAttemptAt;
        this.updatedAt = OffsetDateTime.now();
    }
}