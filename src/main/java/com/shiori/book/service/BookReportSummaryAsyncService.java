package com.shiori.book.service;

import com.shiori.ai.service.AiBookReportSummaryService;
import com.shiori.book.repository.BookReportCacheRepository;
import com.shiori.book.repository.BookReportCacheRepository.CachedReport;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.core.task.TaskExecutor;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClientResponseException;

import java.time.Duration;
import java.time.Instant;
import java.util.Optional;

@Slf4j
@Service
public class BookReportSummaryAsyncService {

    private static final Duration RETRY_DELAY = Duration.ofMinutes(15);

    private final BookReportCacheRepository cacheRepository;
    private final AiBookReportSummaryService summaryService;
    private final TaskExecutor executor;

    public BookReportSummaryAsyncService(
            BookReportCacheRepository cacheRepository,
            AiBookReportSummaryService summaryService,
            @Qualifier("bookReportExecutor") TaskExecutor executor
    ) {
        this.cacheRepository = cacheRepository;
        this.summaryService = summaryService;
        this.executor = executor;
    }

    public void requestGeneration(Long bookId) {
        String token = null;
        try {
            if (cacheRepository.isRetryBlocked(bookId)) {
                return;
            }
            Optional<String> acquired = cacheRepository.tryAcquireSummary(bookId);
            if (acquired.isEmpty()) {
                return;
            }
            token = acquired.get();
            String ownedToken = token;
            executor.execute(() -> generate(bookId, ownedToken));
        } catch (RuntimeException exception) {
            if (token != null) {
                release(bookId, token);
            }
            log.warn("도서 리포트 요약 작업 등록 실패: bookId={}, type={}",
                    bookId, exception.getClass().getSimpleName());
        }
    }

    private void generate(Long bookId, String token) {
        CachedReport original = null;
        String revision = null;
        try {
            Optional<CachedReport> found = cacheRepository.find(bookId);
            if (found.isEmpty()) {
                return;
            }
            original = found.get();
            revision = cacheRepository.findRevision(bookId);
            if (!original.report().hasAnalysisData() || original.report().aiSummary() != null
                    || !original.report().expiresAt().toInstant().isAfter(Instant.now())
                    || cacheRepository.isRetryBlocked(bookId)
                    || !cacheRepository.isSummaryCurrent(bookId, token, revision, original.json())) {
                return;
            }
            // 외부 호출에는 DB 트랜잭션을 걸지 않고 집계 스냅샷만 전달
            String summary = summaryService.generate(original.report());
            boolean stored = cacheRepository.updateSummaryIfCurrent(bookId, token, revision,
                    original, original.report().withSummary(summary));
            log.info("도서 리포트 요약 처리 완료: bookId={}, reflected={}", bookId, stored);
        } catch (RuntimeException exception) {
            if (original != null && revision != null) {
                try {
                    cacheRepository.blockRetryIfCurrent(
                            bookId, token, revision, original.json(), RETRY_DELAY);
                } catch (RuntimeException cacheError) {
                    log.warn("도서 리포트 재시도 대기 기록 실패: bookId={}", bookId);
                }
            }
            String reason = exception instanceof RestClientResponseException http
                    ? "HTTP " + http.getStatusCode().value() : exception.getClass().getSimpleName();
            log.warn("도서 리포트 요약 생성 실패: bookId={}, reason={}", bookId, reason);
        } finally {
            release(bookId, token);
        }
    }

    private void release(Long bookId, String token) {
        try {
            cacheRepository.releaseSummary(bookId, token);
        } catch (RuntimeException exception) {
            log.warn("도서 리포트 요약 잠금 해제 실패: bookId={}", bookId);
        }
    }
}
