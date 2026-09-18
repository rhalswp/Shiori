package com.shiori.review.entity;

import com.shiori.user.entity.User;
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
@Table(name = "review_bookmarks")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class ReviewBookmark {

    @EmbeddedId
    private ReviewBookmarkId id;

    @MapsId("userId")
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @MapsId("reviewId")
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "review_id", nullable = false)
    private Review review;

    @Column(name = "created_at", nullable = false, updatable = false)
    private OffsetDateTime createdAt;

    /** 저장한 사용자와 리뷰의 조합을 한 건의 저장 기록으로 만든다. */
    public static ReviewBookmark create(User user, Review review) {
        ReviewBookmark bookmark = new ReviewBookmark();
        bookmark.user = Objects.requireNonNull(user);
        bookmark.review = Objects.requireNonNull(review);
        bookmark.id = new ReviewBookmarkId(user.getId(), review.getId());
        return bookmark;
    }

    @PrePersist
    private void prePersist() {
        this.createdAt = OffsetDateTime.now(ZoneOffset.UTC);
    }
}
