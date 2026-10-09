package com.shiori.book.support;

import com.shiori.book.dto.response.BookReportResponse;
import com.shiori.book.dto.response.BookReportResponse.*;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.List;

public final class BookReportFixtures {

    private BookReportFixtures() {
    }

    public static BookReportResponse emptyReport() {
        return BookReportResponse.create(
                10L, "테스트 도서", "테스트 저자",
                new ReaderAnalysis(0, List.of(), List.of(), List.of(), List.of()),
                new EmotionAnalysis(0, false, List.of(), List.of()),
                new ReaderReaction(null, 0, 0, 0, 0, 0, List.of(), List.of()),
                OffsetDateTime.now(ZoneOffset.UTC).minusMinutes(1).truncatedTo(ChronoUnit.MICROS)
        );
    }

    public static BookReportResponse reactionReport() {
        BookReportResponse empty = emptyReport();
        return BookReportResponse.create(
                10L, empty.bookTitle(), empty.bookAuthor(), empty.readerAnalysis(), empty.emotionAnalysis(),
                new ReaderReaction(BigDecimal.valueOf(8), 1, 1, 0, 0, 0,
                        List.of(new RatingBucket(8, 1)), List.of()), empty.generatedAt()
        );
    }
}
