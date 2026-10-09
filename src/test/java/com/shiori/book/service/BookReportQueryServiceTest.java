package com.shiori.book.service;

import com.shiori.book.repository.BookReportCacheRepository;
import com.shiori.book.repository.BookReportCacheRepository.CachedReport;
import com.shiori.book.repository.BookRepository;
import com.shiori.global.exception.BusinessException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static com.shiori.book.support.BookReportFixtures.*;
import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class BookReportQueryServiceTest {

    @Mock private BookRepository bookRepository;
    @Mock private BookReportStatsService statsService;
    @Mock private BookReportCacheRepository cacheRepository;
    @Mock private BookReportSummaryAsyncService summaryService;
    @InjectMocks private BookReportQueryService service;

    @Test
    void servesCacheWithoutRecalculatingStatistics() {
        var report = reactionReport().withSummary("요약");
        when(bookRepository.existsById(10L)).thenReturn(true);
        when(cacheRepository.find(10L)).thenReturn(Optional.of(new CachedReport("json", report)));
        assertThat(service.findReport(10L)).isSameAs(report);
        verifyNoInteractions(statsService, summaryService);
    }

    @Test
    void returnsStatisticsBeforeSchedulingSummary() {
        var report = reactionReport();
        when(bookRepository.existsById(10L)).thenReturn(true);
        when(cacheRepository.tryAcquireStats(10L)).thenReturn(Optional.of("token"));
        when(cacheRepository.findRevision(10L)).thenReturn("revision");
        when(statsService.findReport(10L)).thenReturn(report);
        when(cacheRepository.storeIfCurrent(10L, "token", "revision", report)).thenReturn(true);
        assertThat(service.findReport(10L)).isSameAs(report);
        var order = inOrder(cacheRepository, summaryService);
        order.verify(cacheRepository).storeIfCurrent(10L, "token", "revision", report);
        order.verify(summaryService).requestGeneration(10L);
        verify(cacheRepository).releaseStats(10L, "token");
    }

    @Test
    void doesNotScheduleAiForCollectingPage() {
        var report = emptyReport();
        when(bookRepository.existsById(10L)).thenReturn(true);
        when(cacheRepository.find(10L)).thenReturn(Optional.of(new CachedReport("json", report)));
        assertThat(service.findReport(10L)).isSameAs(report);
        verifyNoInteractions(summaryService);
    }

    @Test
    void fallsBackToSqlWithoutAiWhenRedisFails() {
        var report = reactionReport();
        when(bookRepository.existsById(10L)).thenReturn(true);
        when(cacheRepository.find(10L)).thenThrow(new IllegalStateException("Redis"));
        when(statsService.findReport(10L)).thenReturn(report);
        assertThat(service.findReport(10L)).isSameAs(report);
        verifyNoInteractions(summaryService);
    }

    @Test
    void doesNotCacheOrScheduleAiAfterRevisionChanges() {
        var report = reactionReport();
        when(bookRepository.existsById(10L)).thenReturn(true);
        when(cacheRepository.tryAcquireStats(10L)).thenReturn(Optional.of("token"));
        when(cacheRepository.findRevision(10L)).thenReturn("old");
        when(statsService.findReport(10L)).thenReturn(report);
        assertThat(service.findReport(10L)).isSameAs(report);
        verify(statsService, times(2)).findReport(10L);
        verifyNoInteractions(summaryService);
    }

    @Test
    void rejectsUnknownBookBeforeReadingRedis() {
        assertThrows(BusinessException.class, () -> service.findReport(10L));
        verifyNoInteractions(cacheRepository, statsService, summaryService);
    }
}
