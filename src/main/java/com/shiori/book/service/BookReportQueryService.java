package com.shiori.book.service;

import com.shiori.book.dto.response.BookReportResponse;
import com.shiori.book.repository.BookReportCacheRepository;
import com.shiori.book.repository.BookReportCacheRepository.CachedReport;
import com.shiori.book.repository.BookRepository;
import com.shiori.global.exception.BusinessException;
import com.shiori.global.exception.ErrorCode;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.Optional;

@Slf4j
@Service
@RequiredArgsConstructor
public class BookReportQueryService {

    private final BookRepository bookRepository;
    private final BookReportStatsService statsService;
    private final BookReportCacheRepository cacheRepository;
    private final BookReportSummaryAsyncService summaryService;

    public BookReportResponse findReport(Long bookId) {
        if (bookId == null || bookId <= 0) {
            throw new BusinessException(ErrorCode.INVALID_INPUT);
        }
        if (!bookRepository.existsById(bookId)) {
            throw new BusinessException(ErrorCode.BOOK_NOT_FOUND);
        }

        String token = null;
        try {
            Optional<CachedReport> cached = findFresh(bookId);
            if (cached.isPresent()) {
                return cachedResponse(bookId, cached.get());
            }
            Optional<String> acquired = cacheRepository.tryAcquireStats(bookId);
            if (acquired.isEmpty()) {
                // 다른 요청이 계산 중이면 AI는 중복 등록하지 않고 통계만 제공
                Optional<CachedReport> second = findFresh(bookId);
                return second.isPresent() ? second.get().report() : statsService.findReport(bookId);
            }
            token = acquired.get();
            cached = findFresh(bookId);
            if (cached.isPresent()) {
                return cachedResponse(bookId, cached.get());
            }
            String revision = cacheRepository.findRevision(bookId);
            BookReportResponse report = statsService.findReport(bookId);
            if (!cacheRepository.storeIfCurrent(bookId, token, revision, report)) {
                // 계산 중 원본이 바뀌면 이전 스냅샷을 캐시에 남기지 않음
                return statsService.findReport(bookId);
            }
            requestSummary(bookId, report);
            return report;
        } catch (BusinessException exception) {
            throw exception;
        } catch (RuntimeException exception) {
            // Redis 장애 시 SQL 차트는 제공하지만 제한 확인 없이 AI를 호출하지 않음
            log.warn("도서 리포트 조회·캐시 처리 실패: bookId={}, type={}",
                    bookId, exception.getClass().getSimpleName());
            return statsService.findReport(bookId);
        } finally {
            if (token != null) {
                try {
                    cacheRepository.releaseStats(bookId, token);
                } catch (RuntimeException exception) {
                    log.warn("도서 리포트 집계 잠금 해제 실패: bookId={}", bookId);
                }
            }
        }
    }

    private Optional<CachedReport> findFresh(Long bookId) {
        return cacheRepository.find(bookId)
                .filter(cached -> cached.report().expiresAt().toInstant().isAfter(Instant.now()));
    }

    private BookReportResponse cachedResponse(Long bookId, CachedReport cached) {
        requestSummary(bookId, cached.report());
        return cached.report();
    }

    private void requestSummary(Long bookId, BookReportResponse report) {
        if (report.hasAnalysisData() && report.aiSummary() == null) {
            summaryService.requestGeneration(bookId);
        }
    }
}
