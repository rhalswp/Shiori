package com.shiori.book.entity;

import com.shiori.emotion.entity.Emotion;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class BookEmotionScoreTest {

    @Test
    void usesAiScoreFullyWithoutUserReviews() {
        BookEmotion emotion = createEmotion();

        emotion.updateAiScore(new BigDecimal("0.800"));

        assertThat(emotion.getAiScore())
                .isEqualByComparingTo("0.800");
        assertThat(emotion.getMergedScore())
                .isEqualByComparingTo("0.800");
        assertThat(emotion.getReviewSample()).isZero();
    }

    @Test
    void usesEqualWeightsAtFiveUserReviews() {
        BookEmotion emotion = createEmotion();
        emotion.updateAiScore(new BigDecimal("0.800"));

        emotion.updateFromReviews(2, 5);

        assertThat(emotion.getReviewRatio())
                .isEqualByComparingTo("0.400");
        assertThat(emotion.getMergedScore())
                .isEqualByComparingTo("0.600");
        assertThat(emotion.getReviewSample()).isEqualTo(5);
    }

    @Test
    void reducesAiWeightAsUserReviewsIncrease() {
        BookEmotion emotion = createEmotion();
        emotion.updateAiScore(new BigDecimal("0.800"));

        emotion.updateFromReviews(8, 20);

        assertThat(emotion.getMergedScore())
                .isEqualByComparingTo("0.480");
    }

    @Test
    void usesReviewRatioWithoutAiScore() {
        BookEmotion emotion = createEmotion();

        emotion.updateFromReviews(2, 5);

        assertThat(emotion.getAiScore()).isNull();
        assertThat(emotion.getMergedScore())
                .isEqualByComparingTo("0.400");
    }

    @Test
    void recalculatesWhenAiScoreArrivesAfterReviews() {
        BookEmotion emotion = createEmotion();
        emotion.updateFromReviews(2, 5);

        emotion.updateAiScore(new BigDecimal("0.800"));

        assertThat(emotion.getReviewSample()).isEqualTo(5);
        assertThat(emotion.getReviewRatio())
                .isEqualByComparingTo("0.400");
        assertThat(emotion.getMergedScore())
                .isEqualByComparingTo("0.600");
    }

    @Test
    void retainsAiScoreAfterAllUserReviewsAreRemoved() {
        BookEmotion emotion = createEmotion();
        emotion.updateAiScore(new BigDecimal("0.800"));
        emotion.updateFromReviews(2, 5);

        emotion.updateFromReviews(0, 0);

        assertThat(emotion.getReviewRatio())
                .isEqualByComparingTo("0");
        assertThat(emotion.getReviewSample()).isZero();
        assertThat(emotion.getMergedScore())
                .isEqualByComparingTo("0.800");
    }

    @Test
    void rejectsInvalidAiScoresWithoutChangingExistingValue() {
        BookEmotion emotion = createEmotion();
        emotion.updateAiScore(new BigDecimal("0.800"));

        for (String value : new String[]{
                "-0.001", "1.001", "0.1234"
        }) {
            assertThrows(IllegalArgumentException.class,
                    () -> emotion.updateAiScore(
                            new BigDecimal(value)
                    ));
        }

        assertThrows(IllegalArgumentException.class,
                () -> emotion.updateAiScore(null));

        assertThat(emotion.getAiScore())
                .isEqualByComparingTo("0.800");
        assertThat(emotion.getMergedScore())
                .isEqualByComparingTo("0.800");
    }

    private BookEmotion createEmotion() {
        Book book = mock(Book.class);
        Emotion emotion = mock(Emotion.class);

        when(book.getId()).thenReturn(12L);
        when(emotion.getId()).thenReturn(1L);

        return BookEmotion.create(book, emotion);
    }
}