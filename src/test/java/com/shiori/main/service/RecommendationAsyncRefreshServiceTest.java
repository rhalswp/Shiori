package com.shiori.main.service;

import com.shiori.main.repository.RecommendationRefreshRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.core.task.TaskExecutor;
import org.springframework.scheduling.TaskScheduler;

import java.time.Duration;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.ScheduledFuture;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class RecommendationAsyncRefreshServiceTest {

    private static final Long USER_ID = 7L;
    private static final String TOKEN = "owner-token";

    @Mock
    private RecommendationRefreshRepository refreshRepository;

    @Mock
    private RecommendationRefreshService refreshService;

    @Mock
    private TaskExecutor executor;

    @Mock
    private TaskScheduler lockScheduler;

    @Mock
    private ScheduledFuture<?> renewal;

    @Mock
    private RecommendationReasonAsyncService reasonAsyncService;

    private RecommendationAsyncRefreshService service;

    @BeforeEach
    void setUp() {
        service = new RecommendationAsyncRefreshService(
                refreshRepository,
                refreshService,
                reasonAsyncService,
                executor,
                lockScheduler
        );
    }

    @Test
    void skipsRequestWhenAnotherTaskOwnsLock() {
        when(refreshRepository.tryAcquire(USER_ID))
                .thenReturn(Optional.empty());

        service.requestRefresh(USER_ID);

        verifyNoInteractions(executor, lockScheduler, refreshService);
    }

    @Test
    void refreshesOnlyWhenSubmittedTaskRuns() {
        stubTaskRegistration();
        when(refreshRepository.renew(USER_ID, TOKEN)).thenReturn(true);
        when(refreshRepository.findRefreshVersion(USER_ID))
                .thenReturn(Optional.of("version-1"));

        service.requestRefresh(USER_ID);

        verifyNoInteractions(refreshService);

        submittedTask().run();

        verify(refreshService).refresh(
                USER_ID,
                TOKEN,
                Optional.of("version-1")
        );
        verify(refreshRepository).clearIfUnchanged(USER_ID, "version-1");
        verify(renewal).cancel(false);
        verify(refreshRepository).release(USER_ID, TOKEN);
    }

    @Test
    void releasesLockWhenExecutorRejectsTask() {
        stubTaskRegistration();
        doThrow(new RejectedExecutionException("queue full"))
                .when(executor).execute(any(Runnable.class));

        assertDoesNotThrow(() -> service.requestRefresh(USER_ID));

        verifyNoInteractions(refreshService);
        verify(renewal).cancel(false);
        verify(refreshRepository).release(USER_ID, TOKEN);
    }

    @Test
    void skipsRefreshWhenLockOwnershipIsLost() {
        stubTaskRegistration();
        when(refreshRepository.renew(USER_ID, TOKEN)).thenReturn(false);

        service.requestRefresh(USER_ID);
        submittedTask().run();

        verifyNoInteractions(refreshService);
        verify(refreshRepository, never()).findRefreshVersion(USER_ID);
        verify(renewal).cancel(false);
        verify(refreshRepository).release(USER_ID, TOKEN);
    }

    @Test
    void retainsRefreshMarkerWhenGenerationFails() {
        stubTaskRegistration();
        when(refreshRepository.renew(USER_ID, TOKEN)).thenReturn(true);
        when(refreshRepository.findRefreshVersion(USER_ID))
                .thenReturn(Optional.of("version-1"));
        doThrow(new IllegalStateException("generation failed"))
                .when(refreshService).refresh(
                        USER_ID,
                        TOKEN,
                        Optional.of("version-1")
                );

        service.requestRefresh(USER_ID);

        assertDoesNotThrow(() -> submittedTask().run());

        verify(refreshRepository, never())
                .clearIfUnchanged(USER_ID, "version-1");
        verify(renewal).cancel(false);
        verify(refreshRepository).release(USER_ID, TOKEN);
    }

    @Test
    void doesNotPropagateLockAcquisitionFailure() {
        when(refreshRepository.tryAcquire(USER_ID))
                .thenThrow(new IllegalStateException("Redis unavailable"));

        assertDoesNotThrow(() -> service.requestRefresh(USER_ID));

        verifyNoInteractions(executor, lockScheduler, refreshService);
        verify(refreshRepository, never()).release(eq(USER_ID), anyString());
    }

    private void stubTaskRegistration() {
        when(refreshRepository.tryAcquire(USER_ID))
                .thenReturn(Optional.of(TOKEN));

        doReturn(renewal).when(lockScheduler).scheduleAtFixedRate(
                any(Runnable.class),
                any(Instant.class),
                eq(Duration.ofMinutes(1))
        );
    }

    private Runnable submittedTask() {
        ArgumentCaptor<Runnable> task =
                ArgumentCaptor.forClass(Runnable.class);

        verify(executor).execute(task.capture());
        return task.getValue();
    }

    @Test
    void requestsReasonAfterRefreshTaskCompletes() {
        var target = stubRefreshReasonTarget(true);

        service.requestRefresh(USER_ID);

        verifyNoInteractions(reasonAsyncService);

        submittedTask().run();

        verify(reasonAsyncService).requestGeneration(target);
        verifyNoMoreInteractions(reasonAsyncService);
        verify(renewal).cancel(false);
        verify(refreshRepository).release(USER_ID, TOKEN);
    }

    @Test
    void doesNotRequestReasonWhenNewChangeRemainsAfterRefresh() {
        stubRefreshReasonTarget(false);

        service.requestRefresh(USER_ID);
        submittedTask().run();

        verifyNoInteractions(reasonAsyncService);
        verify(renewal).cancel(false);
        verify(refreshRepository).release(USER_ID, TOKEN);
    }

    private RecommendationRefreshService.ReasonTarget stubRefreshReasonTarget(
            boolean versionCleared
    ) {
        stubTaskRegistration();

        var target = new RecommendationRefreshService.ReasonTarget(
                USER_ID,
                12L,
                "데미안",
                "헤르만 헤세",
                OffsetDateTime.parse("2026-10-09T00:00:00Z"),
                List.of("사용자 장르 프로필과 일치합니다.")
        );

        when(refreshRepository.renew(USER_ID, TOKEN))
                .thenReturn(true);
        when(refreshRepository.findRefreshVersion(USER_ID))
                .thenReturn(Optional.of("version-1"));
        when(refreshRepository.clearIfUnchanged(USER_ID, "version-1"))
                .thenReturn(versionCleared);
        when(refreshService.refresh(
                USER_ID,
                TOKEN,
                Optional.of("version-1")
        )).thenReturn(Optional.of(target));

        return target;
    }
}
