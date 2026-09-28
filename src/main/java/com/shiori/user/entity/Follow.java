package com.shiori.user.entity;

import jakarta.persistence.Column;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.MapsId;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Objects;

@Getter
@Entity
@Table(name = "follows")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Follow {

    @EmbeddedId
    private FollowId id;

    @MapsId("followerId")
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "follower_id", nullable = false)
    private User follower;

    @MapsId("followingId")
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "following_id", nullable = false)
    private User following;

    @Column(
            name = "created_at",
            nullable = false,
            updatable = false
    )
    private OffsetDateTime createdAt;

    public static Follow create(
            User follower,
            User following
    ) {
        User source = Objects.requireNonNull(follower);
        User target = Objects.requireNonNull(following);

        if (source.getId().equals(target.getId())) {
            throw new IllegalArgumentException(
                    "자기 자신을 팔로우할 수 없습니다."
            );
        }

        Follow follow = new Follow();
        follow.follower = source;
        follow.following = target;
        follow.id = new FollowId(
                source.getId(),
                target.getId()
        );

        return follow;
    }

    @PrePersist
    private void prePersist() {
        createdAt = OffsetDateTime.now(ZoneOffset.UTC);
    }
}