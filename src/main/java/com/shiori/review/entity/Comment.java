package com.shiori.review.entity;

import com.shiori.user.entity.User;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Objects;

@Getter
@Entity
@Table(name = "comments")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Comment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "review_id", nullable = false)
    private Review review;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "reply_to_user_id")
    private User replyToUser;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "parent_id")
    private Comment parent;

    @Column(nullable = false, length = 1000)
    private String content;

    @Column(
            name = "created_at",
            nullable = false,
            updatable = false
    )
    private OffsetDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private OffsetDateTime updatedAt;

    @Column(name = "deleted_at")
    private OffsetDateTime deletedAt;

    public static Comment create(
            Review review,
            User user,
            String content
    ) {
        Comment comment = new Comment();
        comment.review = Objects.requireNonNull(review);
        comment.user = Objects.requireNonNull(user);
        comment.content = validateContent(content);
        return comment;
    }

    public static Comment reply(
            Review review,
            User user,
            Comment parent,
            User replyToUser,
            String content
    ) {
        Comment comment = new Comment();
        comment.review = Objects.requireNonNull(review);
        comment.user = Objects.requireNonNull(user);
        comment.parent = Objects.requireNonNull(parent);
        comment.replyToUser =
                Objects.requireNonNull(replyToUser);
        comment.content = validateContent(content);
        return comment;
    }

    public void updateContent(String content) {
        validateContent(content);
        this.content = content;
    }

    public void delete() {
        if (deletedAt != null) {
            return;
        }

        deletedAt = OffsetDateTime.now(ZoneOffset.UTC);
    }

    private static String validateContent(String content) {
        if (content == null || content.isBlank()) {
            throw new IllegalArgumentException(
                    "댓글 내용을 입력해 주세요."
            );
        }

        if (content.length() > 1000) {
            throw new IllegalArgumentException(
                    "댓글은 1000자 이하여야 합니다."
            );
        }

        return content;
    }

    @PrePersist
    private void prePersist() {
        OffsetDateTime now =
                OffsetDateTime.now(ZoneOffset.UTC);
        createdAt = now;
        updatedAt = now;
    }

    @PreUpdate
    private void preUpdate() {
        updatedAt = OffsetDateTime.now(ZoneOffset.UTC);
    }
}