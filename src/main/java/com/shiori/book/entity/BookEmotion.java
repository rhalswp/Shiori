package com.shiori.book.entity;

import com.shiori.emotion.entity.Emotion;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Objects;

@Getter
@Entity
@Table(name = "book_emotions")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class BookEmotion {

    @EmbeddedId
    private BookEmotionId id;

    @MapsId("bookId")
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "book_id", nullable = false)
    private Book book;

    @MapsId("emotionId")
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "emotion_id", nullable = false)
    private Emotion emotion;

    @Column(name = "ai_score", precision = 4, scale = 3)
    private BigDecimal aiScore;

    @Column(name = "review_ratio", nullable = false, precision = 4, scale = 3)
    private BigDecimal reviewRatio;

    @Column(name = "merged_score", nullable = false, precision = 4, scale = 3)
    private BigDecimal mergedScore;

    @Column(name = "review_sample", nullable = false)
    private int reviewSample;

    @Column(name = "updated_at", nullable = false)
    private OffsetDateTime updatedAt;

    /** 처음 감정 집계 항목을 만들 때 리뷰 기반 점수는 0으로 시작한다. */
    public static BookEmotion create(Book book, Emotion emotion) {
        BookEmotion result = new BookEmotion();
        result.book = Objects.requireNonNull(book);
        result.emotion = Objects.requireNonNull(emotion);
        result.id = new BookEmotionId(book.getId(), emotion.getId());
        result.reviewRatio = BigDecimal.ZERO;
        result.mergedScore = BigDecimal.ZERO;
        return result;
    }

    /** 리뷰 집계 결과를 저장하며 점수 계산은 서비스에서 수행한다. */
    public void updateReviewMeasurement(
            BigDecimal reviewRatio,
            int reviewSample,
            BigDecimal mergedScore
    ) {
        this.reviewRatio = Objects.requireNonNull(reviewRatio);
        this.reviewSample = reviewSample;
        this.mergedScore = Objects.requireNonNull(mergedScore);
    }

    @PrePersist
    @PreUpdate
    private void touch() {
        this.updatedAt = OffsetDateTime.now(ZoneOffset.UTC);
    }
}
