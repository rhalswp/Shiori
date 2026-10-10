package com.shiori.user.service;

import com.shiori.ai.service.AiUserReportSummaryService;
import com.shiori.user.repository.UserReportGenerationRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.core.task.TaskExecutor;

import java.util.Optional;
import java.util.concurrent.RejectedExecutionException;

import static com.shiori.user.support.UserReportFixtures.*;
import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.mockito.Mockito.*;

class UserReportSummaryAsyncServiceTest {

    private final UserReportGenerationRepository locks = mock(UserReportGenerationRepository.class);
    private final UserReportStorageService storage = mock(UserReportStorageService.class);
    private final AiUserReportSummaryService summary = mock(AiUserReportSummaryService.class);
    private final TaskExecutor executor = mock(TaskExecutor.class);
    private final UserReportStorageService.StoredReport target =
            new UserReportStorageService.StoredReport(10L, 20L, report());
    private UserReportSummaryAsyncService service;

    @BeforeEach
    void setUp() {
        service = new UserReportSummaryAsyncService(locks, storage, summary, executor);
    }

    @Test
    void queuesWithoutCallingGeminiInRequestThread() {
        when(locks.tryAcquire(10L)).thenReturn(Optional.of("owner"));
        service.requestGeneration(target);
        verify(executor).execute(any());
        verifyNoInteractions(summary, storage);
    }

    @Test
    void generatesAndStoresCurrentSnapshot() {
        stubRunnable();
        when(storage.isCurrent(20L, 10L)).thenReturn(true);
        when(summary.generate(target.report())).thenReturn("해석");
        when(storage.updateComment(20L, 10L, "해석")).thenReturn(true);
        service.requestGeneration(target);
        submittedTask().run();
        var order = inOrder(storage, summary);
        order.verify(storage).isCurrent(20L, 10L);
        order.verify(summary).generate(target.report());
        order.verify(storage).updateComment(20L, 10L, "해석");
        verify(locks).release(10L, "owner");
    }

    @Test
    void doesNotCallAiForReplacedSnapshot() {
        stubRunnable();
        when(storage.isCurrent(20L, 10L)).thenReturn(false);
        service.requestGeneration(target);
        submittedTask().run();
        verifyNoInteractions(summary);
        verify(locks).release(10L, "owner");
    }

    @Test
    void blocksRetryWithoutFailingStatisticsOnAiError() {
        stubRunnable();
        when(storage.isCurrent(20L, 10L)).thenReturn(true);
        when(summary.generate(target.report())).thenThrow(new IllegalStateException("한도 초과"));
        service.requestGeneration(target);
        assertDoesNotThrow(() -> submittedTask().run());
        verify(locks).blockRetry(10L);
        verify(storage, never()).updateComment(any(), any(), any());
        verify(locks).release(10L, "owner");
    }

    @Test
    void doesNotOverwriteAfterLeaseLoss() {
        when(locks.tryAcquire(10L)).thenReturn(Optional.of("owner"));
        when(locks.isOwner(10L, "owner")).thenReturn(true, false);
        when(storage.isCurrent(20L, 10L)).thenReturn(true);
        when(summary.generate(target.report())).thenReturn("해석");
        service.requestGeneration(target);
        submittedTask().run();
        verify(storage, never()).updateComment(any(), any(), any());
    }

    @Test
    void skipsBlockedOrAlreadyOwnedJobs() {
        when(locks.isRetryBlocked(10L)).thenReturn(true);
        service.requestGeneration(target);
        verifyNoInteractions(executor, storage, summary);
        when(locks.isRetryBlocked(10L)).thenReturn(false);
        when(locks.tryAcquire(10L)).thenReturn(Optional.empty());
        service.requestGeneration(target);
        verifyNoInteractions(executor, storage, summary);
    }

    @Test
    void releasesLeaseOnFullQueueOrRedisFailure() {
        when(locks.tryAcquire(10L)).thenReturn(Optional.of("owner"));
        doThrow(new RejectedExecutionException()).when(executor).execute(any());
        assertDoesNotThrow(() -> service.requestGeneration(target));
        verify(locks).release(10L, "owner");
        when(locks.isRetryBlocked(10L)).thenThrow(new IllegalStateException("Redis 장애"));
        assertDoesNotThrow(() -> service.requestGeneration(target));
        verifyNoInteractions(summary, storage);
    }

    private void stubRunnable() {
        when(locks.tryAcquire(10L)).thenReturn(Optional.of("owner"));
        when(locks.isOwner(10L, "owner")).thenReturn(true);
    }

    private Runnable submittedTask() {
        var captor = ArgumentCaptor.forClass(Runnable.class);
        verify(executor).execute(captor.capture());
        assertThat(captor.getValue()).isNotNull();
        return captor.getValue();
    }
}
