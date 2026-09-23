package com.shiori.notification.entity;

import com.shiori.user.entity.User;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.MapsId;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import lombok.AccessLevel;
import lombok.Getter;

import java.util.Objects;

@Getter
@Entity
@Table(name = "notification_settings")
public class NotificationSettings {

    @Version
    @Column(nullable = false)
    private Long version;

    @Id
    @Column(name = "user_id")
    private Long userId;

    @Getter(AccessLevel.NONE)
    @MapsId
    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id")
    private User user;

    @Column(name = "like_enabled", nullable = false)
    private boolean likeEnabled;

    @Column(name = "comment_enabled", nullable = false)
    private boolean commentEnabled;

    @Column(name = "reply_enabled", nullable = false)
    private boolean replyEnabled;

    @Column(name = "follow_enabled", nullable = false)
    private boolean followEnabled;

    @Column(name = "new_review_enabled", nullable = false)
    private boolean newReviewEnabled;

    protected NotificationSettings() {
    }

    private NotificationSettings(User user) {
        this.user = Objects.requireNonNull(user);
        this.likeEnabled = true;
        this.commentEnabled = true;
        this.replyEnabled = true;
        this.followEnabled = true;
        this.newReviewEnabled = true;
    }

    public static NotificationSettings createDefault(User user) {
        return new NotificationSettings(user);
    }

    public void update(
            Boolean likeEnabled,
            Boolean commentEnabled,
            Boolean replyEnabled,
            Boolean followEnabled,
            Boolean newReviewEnabled
    ) {
        if (likeEnabled != null) {
            this.likeEnabled = likeEnabled;
        }
        if (commentEnabled != null) {
            this.commentEnabled = commentEnabled;
        }
        if (replyEnabled != null) {
            this.replyEnabled = replyEnabled;
        }
        if (followEnabled != null) {
            this.followEnabled = followEnabled;
        }
        if (newReviewEnabled != null) {
            this.newReviewEnabled = newReviewEnabled;
        }
    }

}
