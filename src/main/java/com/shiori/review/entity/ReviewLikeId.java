package com.shiori.review.entity;

import jakarta.persistence.Embeddable;

import java.io.Serializable;
import java.util.Objects;

@Embeddable
public class ReviewLikeId implements Serializable {

    private Long userId;
    private Long reviewId;

    protected ReviewLikeId() {
    }

    public ReviewLikeId(
            Long userId,
            Long reviewId
    ) {
        this.userId = Objects.requireNonNull(userId);
        this.reviewId = Objects.requireNonNull(reviewId);
    }

    public Long getUserId() {
        return userId;
    }

    public Long getReviewId() {
        return reviewId;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }

        if (!(other instanceof ReviewLikeId that)) {
            return false;
        }

        return Objects.equals(userId, that.userId)
                && Objects.equals(reviewId, that.reviewId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(userId, reviewId);
    }
}