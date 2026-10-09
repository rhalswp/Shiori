package com.shiori.book.service;

import com.shiori.ai.exception.GeminiQuotaExceededException;
import com.shiori.ai.service.AiBookReportSummaryService;
import com.shiori.book.repository.BookReportCacheRepository;
import com.shiori.book.repository.BookReportCacheRepository.CachedReport;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.core.task.TaskExecutor;

import java.time.Duration;
import java.util.Optional;
import java.util.concurrent.RejectedExecutionException;

import static com.shiori.book.support.BookReportFixtures.*;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class BookReportSummaryAsyncServiceTest {

    @Mock private BookReportCacheRepository cacheRepository;
    @Mock private AiBookReportSummaryService summaryService;
    @Mock private TaskExecutor executor;
    private BookReportSummaryAsyncService service;

    @BeforeEach
    void setUp() {
        service = new BookReportSummaryAsyncService(cacheRepository, summaryService, executor);
    }

    @Test
    void schedulesWithoutCallingAiOnRequestThread() {
        when(cacheRepository.tryAcquireSummary(10L)).thenReturn(Optional.of("token"));
        service.requestGeneration(10L);
        verify(executor).execute(any(Runnable.class));
        verifyNoInteractions(summaryService);
    }

    @Test
    void generatesAndAtomicallyUpdatesCurrentSnapshot() {
        var cached = stubCurrent();
        when(summaryService.generate(cached.report())).thenReturn("요약");
        service.requestGeneration(10L);
        submitted().run();
        verify(cacheRepository).updateSummaryIfCurrent(
                10L, "token", "revision", cached, cached.report().withSummary("요약"));
        verify(cacheRepository).releaseSummary(10L, "token");
    }

    @Test
    void skipsApiWhenOriginalSnapshotIsNoLongerCurrent() {
        var cached = stubFound();
        when(cacheRepository.isSummaryCurrent(10L, "token", "revision", cached.json()))
                .thenReturn(false);
        service.requestGeneration(10L);
        submitted().run();
        verifyNoInteractions(summaryService);
        verify(cacheRepository).releaseSummary(10L, "token");
    }

    @Test
    void blocksRepeatedAttemptsAfterQuotaExhaustion() {
        var cached = stubCurrent();
        when(summaryService.generate(cached.report())).thenThrow(new GeminiQuotaExceededException());
        service.requestGeneration(10L);
        assertDoesNotThrow(() -> submitted().run());
        verify(cacheRepository).blockRetryIfCurrent(
                10L, "token", "revision", cached.json(), Duration.ofMinutes(15));
        verify(cacheRepository, never()).updateSummaryIfCurrent(any(), any(), any(), any(), any());
    }

    @Test
    void doesNotScheduleWhileRetryIsBlocked() {
        when(cacheRepository.isRetryBlocked(10L)).thenReturn(true);
        service.requestGeneration(10L);
        verifyNoInteractions(executor, summaryService);
        verify(cacheRepository, never()).tryAcquireSummary(10L);
    }

    @Test
    void releasesLeaseIfQueueRejectsTask() {
        when(cacheRepository.tryAcquireSummary(10L)).thenReturn(Optional.of("token"));
        doThrow(new RejectedExecutionException()).when(executor).execute(any(Runnable.class));
        assertDoesNotThrow(() -> service.requestGeneration(10L));
        verify(cacheRepository).releaseSummary(10L, "token");
        verifyNoInteractions(summaryService);
    }

    private CachedReport stubFound() {
        var cached = new CachedReport("snapshot", reactionReport());
        when(cacheRepository.tryAcquireSummary(10L)).thenReturn(Optional.of("token"));
        when(cacheRepository.find(10L)).thenReturn(Optional.of(cached));
        when(cacheRepository.findRevision(10L)).thenReturn("revision");
        return cached;
    }

    private CachedReport stubCurrent() {
        var cached = stubFound();
        when(cacheRepository.isSummaryCurrent(10L, "token", "revision", cached.json()))
                .thenReturn(true);
        return cached;
    }

    private Runnable submitted() {
        var captured = ArgumentCaptor.forClass(Runnable.class);
        verify(executor).execute(captured.capture());
        return captured.getValue();
    }
}
