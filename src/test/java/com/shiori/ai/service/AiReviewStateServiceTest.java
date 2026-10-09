package com.shiori.ai.service;

import com.shiori.book.entity.Book;
import com.shiori.book.entity.BookAnalysisStatus;
import com.shiori.book.repository.BookRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AiReviewStateServiceTest {

    @Mock
    private BookRepository bookRepository;

    @Mock
    private Book book;

    private AiReviewStateService service;

    @BeforeEach
    void setUp() {
        service = new AiReviewStateService(
                bookRepository
        );
    }

    @Test
    void claimsPendingBookWithoutCountingRetry() {
        stubBook(BookAnalysisStatus.PENDING);
        stubMetadata();

        var target = service.claim(12L, false).orElseThrow();

        assertThat(target.bookId()).isEqualTo(12L);
        assertThat(target.title()).isEqualTo("데미안");
        assertThat(target.isbn()).isEqualTo("9788937460449");

        verify(book).startAiAnalysis();
        verify(book, never()).recordAiRetry();
    }

    @Test
    void claimsFailedBookWhenRetryIsRequested() {
        stubBook(BookAnalysisStatus.FAILED);
        stubMetadata();

        assertThat(service.claim(12L, true)).isPresent();

        var order = inOrder(book);
        order.verify(book).startAiAnalysis();
        order.verify(book).recordAiRetry();
    }

    @Test
    void skipsFailedBookWithoutRetryRequest() {
        stubBook(BookAnalysisStatus.FAILED);

        assertThat(service.claim(12L, false)).isEmpty();

        verify(book, never()).startAiAnalysis();
        verify(book, never()).recordAiRetry();
    }

    @Test
    void skipsProcessingAndCompletedBooksEvenWithRetryRequest() {
        when(bookRepository.findForUpdate(12L))
                .thenReturn(Optional.of(book));

        for (BookAnalysisStatus status : new BookAnalysisStatus[]{
                BookAnalysisStatus.PROCESSING,
                BookAnalysisStatus.COMPLETED
        }) {
            when(book.getAiAnalysisStatus()).thenReturn(status);

            assertThat(service.claim(12L, true)).isEmpty();
        }

        verify(book, never()).startAiAnalysis();
        verify(book, never()).recordAiRetry();
    }

    @Test
    void rejectsMissingBook() {
        when(bookRepository.findForUpdate(12L))
                .thenReturn(Optional.empty());

        assertThrows(IllegalStateException.class,
                () -> service.claim(12L, false));
    }

    @Test
    void rejectsInvalidIdBeforeQuerying() {
        for (Long id : new Long[]{null, 0L, -1L}) {
            assertThrows(IllegalArgumentException.class,
                    () -> service.claim(id, false));
        }

        verifyNoInteractions(bookRepository);
    }

    private void stubBook(BookAnalysisStatus status) {
        when(bookRepository.findForUpdate(12L))
                .thenReturn(Optional.of(book));
        when(book.getAiAnalysisStatus()).thenReturn(status);
    }

    private void stubMetadata() {
        when(book.getId()).thenReturn(12L);
        when(book.getTitle()).thenReturn("데미안");
        when(book.getAuthor()).thenReturn("헤르만 헤세");
        when(book.getIsbn()).thenReturn("9788937460449");
        when(book.getContents()).thenReturn("테스트 책소개");
    }

    @Test
    void recordsFailureForProcessingBook() {
        stubBook(BookAnalysisStatus.PROCESSING);

        service.fail(12L, "작품 식별 또는 리뷰 생성 정보 부족");

        verify(book).failAiAnalysis(
                "작품 식별 또는 리뷰 생성 정보 부족"
        );
    }

    @Test
    void recordsRetryForProcessingBook() {
        stubBook(BookAnalysisStatus.PROCESSING);

        service.recordRetry(12L);

        verify(book).recordAiRetry();
    }

    @Test
    void rejectsFailureAndRetryOutsideProcessing() {
        when(bookRepository.findForUpdate(12L))
                .thenReturn(Optional.of(book));

        for (BookAnalysisStatus status : new BookAnalysisStatus[]{
                BookAnalysisStatus.PENDING,
                BookAnalysisStatus.FAILED,
                BookAnalysisStatus.COMPLETED
        }) {
            when(book.getAiAnalysisStatus()).thenReturn(status);

            assertThrows(IllegalStateException.class,
                    () -> service.fail(12L, "실패"));

            assertThrows(IllegalStateException.class,
                    () -> service.recordRetry(12L));
        }

        verify(book, never()).failAiAnalysis(anyString());
        verify(book, never()).recordAiRetry();
    }

    @Test
    void rejectsInvalidIdsForFailureAndRetryBeforeQuerying() {
        for (Long id : new Long[]{null, 0L, -1L}) {
            assertThrows(IllegalArgumentException.class,
                    () -> service.fail(id, "실패"));

            assertThrows(IllegalArgumentException.class,
                    () -> service.recordRetry(id));
        }

        verifyNoInteractions(bookRepository);
    }

    @Test
    void capturesPreviousFailureBeforeStartingProcessing() {
        stubBook(BookAnalysisStatus.FAILED);
        stubMetadata();
        when(book.getAiFailReason()).thenReturn("이전 생성 실패");

        var target = service.claim(12L, true).orElseThrow();

        assertThat(target.previousStatus())
                .isEqualTo(BookAnalysisStatus.FAILED);
        assertThat(target.previousFailReason())
                .isEqualTo("이전 생성 실패");

        var order = inOrder(book);
        order.verify(book).getAiFailReason();
        order.verify(book).startAiAnalysis();
        order.verify(book).recordAiRetry();
    }

    @Test
    void delegatesDeferredStateRestoration() {
        stubBook(BookAnalysisStatus.PROCESSING);

        var target = new AiReviewGenerationTarget(
                12L,
                "데미안",
                "헤르만 헤세",
                "9788937460449",
                "테스트 책소개",
                BookAnalysisStatus.FAILED,
                "이전 생성 실패"
        );

        service.defer(target);

        verify(book).deferAiAnalysis(
                BookAnalysisStatus.FAILED,
                "이전 생성 실패"
        );
        verify(book, never()).failAiAnalysis(anyString());
    }

    @Test
    void rejectsDeferringCompletedBook() {
        stubBook(BookAnalysisStatus.COMPLETED);

        var target = new AiReviewGenerationTarget(
                12L,
                "데미안",
                "헤르만 헤세",
                "9788937460449",
                "테스트 책소개",
                BookAnalysisStatus.PENDING,
                null
        );

        assertThrows(
                IllegalStateException.class,
                () -> service.defer(target)
        );

        verify(book, never()).deferAiAnalysis(any(), any());
    }
}
