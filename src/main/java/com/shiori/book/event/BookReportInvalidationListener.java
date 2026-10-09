package com.shiori.book.event;

import com.shiori.book.repository.BookReportCacheRepository;
import com.shiori.search.event.ReviewSearchIndexChangedEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Slf4j
@Component
@RequiredArgsConstructor
public class BookReportInvalidationListener {

    private final BookReportCacheRepository cacheRepository;

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onReviewChanged(ReviewSearchIndexChangedEvent event) {
        invalidate(event.bookId());
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onReadCompleted(BookReadCompletedEvent event) {
        invalidate(event.bookId());
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onReportChanged(BookReportChangedEvent event) {
        invalidate(event.bookId());
    }

    private void invalidate(Long bookId) {
        if (bookId == null) {
            return;
        }
        try {
            // 롤백된 변경은 캐시에 반영하지 않고 성공한 원본 변경만 무효화
            cacheRepository.invalidate(bookId);
        } catch (RuntimeException exception) {
            log.warn("도서 리포트 캐시 무효화 실패: bookId={}", bookId);
        }
    }
}
