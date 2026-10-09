package com.shiori.book.dto.response;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static com.shiori.book.support.BookReportFixtures.*;
import static org.assertj.core.api.Assertions.assertThat;

class BookReportResponseTest {

    @Test
    void showsOnlyCollectingPageWithoutAnalysisData() {
        assertThat(emptyReport().pages()).containsExactly(BookReportResponse.Page.DATA_COLLECTING);
        assertThat(emptyReport().withSummary("자료 없는 요약").pages())
                .containsExactly(BookReportResponse.Page.DATA_COLLECTING);
    }

    @Test
    void placesSummaryFirstAndPreservesExpiry() {
        var original = reactionReport();
        var updated = original.withSummary("등록된 평점은 8점입니다.");
        assertThat(updated.pages()).containsExactly(
                BookReportResponse.Page.AI_SUMMARY, BookReportResponse.Page.READER_REACTION);
        assertThat(updated.generatedAt()).isEqualTo(original.generatedAt());
        assertThat(updated.expiresAt()).isEqualTo(original.expiresAt());
    }

    @Test
    void showsEmotionPageEvenWhenIndependentScoresAreZero() {
        var empty = emptyReport();
        var emotion = new BookReportResponse.EmotionScore(1L, "위로", BigDecimal.ZERO);
        var result = BookReportResponse.create(10L, "제목", "저자", empty.readerAnalysis(),
                new BookReportResponse.EmotionAnalysis(1, false, List.of(emotion), List.of()),
                empty.readerReaction(), empty.generatedAt());
        assertThat(result.pages()).containsExactly(BookReportResponse.Page.EMOTION_ANALYSIS);
    }

    @Test
    void showsReactionPageForWishOnlyDataWithoutInventingAverageRating() {
        var empty = emptyReport();
        var result = BookReportResponse.create(10L, "제목", "저자", empty.readerAnalysis(),
                empty.emotionAnalysis(),
                new BookReportResponse.ReaderReaction(null, 0, 0, 0, 0, 3, List.of(), List.of()),
                empty.generatedAt());
        assertThat(result.pages()).containsExactly(BookReportResponse.Page.READER_REACTION);
        assertThat(result.readerReaction().averageRating()).isNull();
    }
}
