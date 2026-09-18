package com.shiori.book.entity;

import com.shiori.emotion.entity.Emotion;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class BookEmotionScoreTest {

    @Test
    void usesReviewRatioBeforeAiAnalysis() {
        BookEmotion score = createScore();

        score.updateFromReviews(1, 2);

        assertEquals(new BigDecimal("0.500"), score.getReviewRatio());
        assertEquals(new BigDecimal("0.500"), score.getMergedScore());
        assertEquals(2, score.getReviewSample());
    }

    @Test
    void mixesAiAndReviewScoresAsReviewsGrow() {
        BookEmotion score = createScore();
        ReflectionTestUtils.setField(score, "aiScore", new BigDecimal("0.800"));

        score.updateFromReviews(1, 5);

        assertEquals(new BigDecimal("0.200"), score.getReviewRatio());
        assertEquals(new BigDecimal("0.500"), score.getMergedScore());
        assertEquals(5, score.getReviewSample());
    }

    @Test
    void rejectsImpossibleReviewCounts() {
        BookEmotion score = createScore();

        assertThrows(IllegalArgumentException.class,
                () -> score.updateFromReviews(3, 2));
    }

    private BookEmotion createScore() {
        Book book = mock(Book.class);
        Emotion emotion = mock(Emotion.class);
        when(book.getId()).thenReturn(1L);
        when(emotion.getId()).thenReturn(2L);
        return BookEmotion.create(book, emotion);
    }
}
