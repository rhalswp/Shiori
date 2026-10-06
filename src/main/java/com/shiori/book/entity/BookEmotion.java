package com.shiori.book.entity;

import com.shiori.emotion.entity.Emotion;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.math.MathContext;
import java.math.RoundingMode;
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

    private BigDecimal calculateMergedScore(
            BigDecimal ratio,
            int sample
    ) {
        BigDecimal merged = ratio;

        if (aiScore != null) {
            BigDecimal aiWeight = BigDecimal.valueOf(5)
                    .divide(
                            BigDecimal.valueOf(5L + sample),
                            MathContext.DECIMAL64
                    );

            merged = aiScore.multiply(aiWeight)
                    .add(
                            ratio.multiply(
                                    BigDecimal.ONE.subtract(aiWeight)
                            )
                    );
        }

        return merged.setScale(3, RoundingMode.HALF_UP);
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

    /** AI 초기 점수를 저장하고 기존 리뷰 실측값과 다시 합산한다. */
    public void updateAiScore(BigDecimal score) {
        if (score == null
                || score.compareTo(BigDecimal.ZERO) < 0
                || score.compareTo(BigDecimal.ONE) > 0
                || score.stripTrailingZeros().scale() > 3) {
            throw new IllegalArgumentException(
                    "AI 감정 점수는 소수점 이하 최대 3자리의 0~1 값이어야 합니다."
            );
        }

        this.aiScore = score.setScale(
                3,
                RoundingMode.UNNECESSARY
        );

        this.mergedScore = calculateMergedScore(
                reviewRatio,
                reviewSample
        );
    }

    /** 발행 리뷰의 감정 선택 비율과 AI 점수를 합쳐 최종 점수를 계산한다. */
    public void updateFromReviews(
            int selectedCount,
            int totalReviews
    ) {
        if (totalReviews < 0
                || selectedCount < 0
                || selectedCount > totalReviews) {
            throw new IllegalArgumentException(
                    "리뷰 감정 집계 수를 확인해 주세요."
            );
        }

        BigDecimal ratio = totalReviews == 0
                ? BigDecimal.ZERO
                : BigDecimal.valueOf(selectedCount)
                  .divide(
                          BigDecimal.valueOf(totalReviews),
                          MathContext.DECIMAL64
                  );

        updateReviewMeasurement(
                ratio.setScale(3, RoundingMode.HALF_UP),
                totalReviews,
                calculateMergedScore(ratio, totalReviews)
        );
    }

    @PrePersist
    @PreUpdate
    private void touch() {
        this.updatedAt = OffsetDateTime.now(ZoneOffset.UTC);
    }
}
