package com.shiori.review.entity;

import com.shiori.user.entity.User;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Objects;

@Getter
@Entity
@Table(name = "review_images")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class ReviewImage {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "review_id")
    private Review review;

    @Column(name = "image_url", nullable = false, length = 500)
    private String imageUrl;

    @Column(name = "is_thumbnail", nullable = false)
    private boolean thumbnail;

    @Column(name = "display_order", nullable = false)
    private int displayOrder;

    @Column(name = "created_at", nullable = false, updatable = false)
    private OffsetDateTime createdAt;

    /** 리뷰에 연결하기 전에도 업로드한 사진의 소유자와 주소를 기록한다. */
    public static ReviewImage uploaded(User user, String imageUrl) {
        ReviewImage image = new ReviewImage();
        image.user = Objects.requireNonNull(user);
        image.imageUrl = Objects.requireNonNull(imageUrl);
        return image;
    }

    /** 사진 소유자가 리뷰 작성자와 같을 때 순서와 대표 사진 여부를 지정해 연결한다. */
    public void attachTo(Review review, int displayOrder, boolean thumbnail) {
        Objects.requireNonNull(review, "리뷰가 필요합니다.");
        if (this.review != null) {
            throw new IllegalStateException("Image is already attached to a review.");
        }
        User author = review.getUser();
        if (user != author && (user.getId() == null
                || !Objects.equals(user.getId(), author.getId()))) {
            throw new IllegalArgumentException("Image and review must have the same owner.");
        }
        this.review = Objects.requireNonNull(review);
        this.displayOrder = displayOrder;
        this.thumbnail = thumbnail;
    }

    @PrePersist
    private void prePersist() {
        this.createdAt = OffsetDateTime.now(ZoneOffset.UTC);
    }
}
