package com.shiori.ai.service;

import com.shiori.book.entity.Book;
import com.shiori.book.entity.BookAnalysisStatus;
import com.shiori.book.repository.BookRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

@Service
@RequiredArgsConstructor
public class AiReviewStateService {

    private final BookRepository bookRepository;

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public Optional<AiReviewGenerationTarget> claim(
            Long bookId,
            boolean retryFailed
    ) {
        if (bookId == null || bookId <= 0) {
            throw new IllegalArgumentException(
                    "도서 ID는 양수여야 합니다."
            );
        }

        Book book = bookRepository.findForUpdate(bookId)
                .orElseThrow(() -> new IllegalStateException(
                        "AI 리뷰를 생성할 도서를 찾을 수 없습니다."
                ));

        BookAnalysisStatus status = book.getAiAnalysisStatus();

        boolean pending = status == BookAnalysisStatus.PENDING;
        boolean failed = status == BookAnalysisStatus.FAILED;

        if (!pending && !(retryFailed && failed)) {
            return Optional.empty();
        }

        // 처리 시작 시 지워지는 이전 실패 사유까지 보관
        AiReviewGenerationTarget target = new AiReviewGenerationTarget(
                book.getId(),
                book.getTitle(),
                book.getAuthor(),
                book.getIsbn(),
                book.getContents(),
                status,
                book.getAiFailReason()
        );

        book.startAiAnalysis();

        if (failed) {
            book.recordAiRetry();
        }

        return Optional.of(target);
    }

    /** 실패 상태 기록은 리뷰 저장 트랜잭션과 분리한다. */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void fail(Long bookId, String reason) {
        Book book = findProcessingBook(bookId);
        book.failAiAnalysis(reason);
    }

    /** 동일 작업 안에서 추가 API 호출을 시도하기 전에 기록한다. */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void recordRetry(Long bookId) {
        Book book = findProcessingBook(bookId);
        book.recordAiRetry();
    }

    private Book findProcessingBook(Long bookId) {
        if (bookId == null || bookId <= 0) {
            throw new IllegalArgumentException(
                    "도서 ID는 양수여야 합니다."
            );
        }

        Book book = bookRepository.findForUpdate(bookId)
                .orElseThrow(() -> new IllegalStateException(
                        "AI 처리 상태를 변경할 도서를 찾을 수 없습니다."
                ));

        if (book.getAiAnalysisStatus()
                != BookAnalysisStatus.PROCESSING) {
            throw new IllegalStateException(
                    "AI 처리 중인 도서만 상태를 변경할 수 있습니다."
            );
        }

        return book;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void defer(AiReviewGenerationTarget target) {
        Book book = findProcessingBook(target.bookId());

        book.deferAiAnalysis(
                target.previousStatus(),
                target.previousFailReason()
        );
    }
}
