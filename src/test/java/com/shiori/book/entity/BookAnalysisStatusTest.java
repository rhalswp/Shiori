package com.shiori.book.entity;

import com.shiori.genre.entity.Genre;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;

class BookAnalysisStatusTest {

    @Test
    void startsFromPending() {
        Book book = createBook();

        assertThat(book.getAiAnalysisStatus())
                .isEqualTo(BookAnalysisStatus.PENDING);
        assertThat(book.getAiRetryCount()).isZero();

        book.startAiAnalysis();

        assertThat(book.getAiAnalysisStatus())
                .isEqualTo(BookAnalysisStatus.PROCESSING);
    }

    @Test
    void completesProcessing() {
        Book book = createBook();
        book.startAiAnalysis();

        book.completeAiAnalysis();

        assertThat(book.getAiAnalysisStatus())
                .isEqualTo(BookAnalysisStatus.COMPLETED);
        assertThat(book.getAiFailReason()).isNull();
    }

    @Test
    void recordsFailureAndAllowsRestart() {
        Book book = createBook();
        book.startAiAnalysis();

        book.failAiAnalysis("  정보 부족  ");

        assertThat(book.getAiAnalysisStatus())
                .isEqualTo(BookAnalysisStatus.FAILED);
        assertThat(book.getAiFailReason())
                .isEqualTo("정보 부족");

        book.startAiAnalysis();
        book.recordAiRetry();

        assertThat(book.getAiAnalysisStatus())
                .isEqualTo(BookAnalysisStatus.PROCESSING);
        assertThat(book.getAiFailReason()).isNull();
        assertThat(book.getAiRetryCount()).isEqualTo((short) 1);
    }

    @Test
    void truncatesFailureReasonToTwoHundredCharacters() {
        Book book = createBook();
        book.startAiAnalysis();

        book.failAiAnalysis("가".repeat(201));

        assertThat(book.getAiFailReason())
                .isEqualTo("가".repeat(200));
    }

    @Test
    void rejectsBlankFailureReasonWithoutChangingStatus() {
        Book book = createBook();
        book.startAiAnalysis();

        assertThrows(IllegalArgumentException.class,
                () -> book.failAiAnalysis(" "));

        assertThat(book.getAiAnalysisStatus())
                .isEqualTo(BookAnalysisStatus.PROCESSING);
    }

    @Test
    void rejectsResultsBeforeProcessingStarts() {
        Book book = createBook();

        assertThrows(IllegalStateException.class,
                book::completeAiAnalysis);
        assertThrows(IllegalStateException.class,
                () -> book.failAiAnalysis("실패"));
        assertThrows(IllegalStateException.class,
                book::recordAiRetry);
    }

    @Test
    void rejectsDuplicateStartAndRestartAfterCompletion() {
        Book book = createBook();
        book.startAiAnalysis();

        assertThrows(IllegalStateException.class,
                book::startAiAnalysis);

        book.completeAiAnalysis();

        assertThrows(IllegalStateException.class,
                book::startAiAnalysis);
    }

    private Book createBook() {
        return Book.create(
                "9788937460449",
                "데미안",
                "헤르만 헤세",
                "민음사",
                "https://example.com/cover.jpg",
                "테스트 책소개",
                null,
                mock(Genre.class)
        );
    }

    @Test
    void restoresPendingStatusWhenProcessingIsDeferred() {
        Book book = createBook();
        book.startAiAnalysis();

        book.deferAiAnalysis(BookAnalysisStatus.PENDING, null);

        assertThat(book.getAiAnalysisStatus())
                .isEqualTo(BookAnalysisStatus.PENDING);
        assertThat(book.getAiFailReason()).isNull();

        book.startAiAnalysis();

        assertThat(book.getAiAnalysisStatus())
                .isEqualTo(BookAnalysisStatus.PROCESSING);
    }

    @Test
    void restoresPreviousFailureWithoutRemovingRetryHistory() {
        Book book = createBook();
        book.startAiAnalysis();
        book.failAiAnalysis("이전 생성 실패");

        String previousReason = book.getAiFailReason();

        book.startAiAnalysis();
        book.recordAiRetry();

        book.deferAiAnalysis(
                BookAnalysisStatus.FAILED,
                previousReason
        );

        assertThat(book.getAiAnalysisStatus())
                .isEqualTo(BookAnalysisStatus.FAILED);
        assertThat(book.getAiFailReason())
                .isEqualTo("이전 생성 실패");
        assertThat(book.getAiRetryCount())
                .isEqualTo((short) 1);
    }

    @Test
    void rejectsDeferringBeforeProcessingStarts() {
        Book book = createBook();

        assertThrows(
                IllegalStateException.class,
                () -> book.deferAiAnalysis(
                        BookAnalysisStatus.PENDING,
                        null
                )
        );

        assertThat(book.getAiAnalysisStatus())
                .isEqualTo(BookAnalysisStatus.PENDING);
    }

    @Test
    void rejectsInvalidRestoreStatusWithoutChangingBook() {
        Book book = createBook();
        book.startAiAnalysis();

        for (BookAnalysisStatus status : new BookAnalysisStatus[]{
                null,
                BookAnalysisStatus.PROCESSING,
                BookAnalysisStatus.COMPLETED
        }) {
            assertThrows(
                    IllegalArgumentException.class,
                    () -> book.deferAiAnalysis(status, null)
            );
        }

        assertThat(book.getAiAnalysisStatus())
                .isEqualTo(BookAnalysisStatus.PROCESSING);
    }
}