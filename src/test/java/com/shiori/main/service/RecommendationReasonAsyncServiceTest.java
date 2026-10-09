package com.shiori.main.service;

import com.shiori.ai.service.AiRecommendationGenerationService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.core.task.TaskExecutor;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.concurrent.RejectedExecutionException;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class RecommendationReasonAsyncServiceTest {

    private static final String REASON =
            "선호하시는 장르와 연결되는 도서예요.";

    private static final RecommendationRefreshService.ReasonTarget TARGET =
            new RecommendationRefreshService.ReasonTarget(
                    7L,
                    12L,
                    "데미안",
                    "헤르만 헤세",
                    OffsetDateTime.parse("2026-10-09T00:00:00Z"),
                    List.of("사용자 장르 프로필과 일치합니다.")
            );

    @Mock
    private AiRecommendationGenerationService generationService;

    @Mock
    private RecommendationReasonService reasonService;

    @Mock
    private TaskExecutor executor;

    @Captor
    private ArgumentCaptor<Runnable> taskCaptor;

    private RecommendationReasonAsyncService service;

    @BeforeEach
    void setUp() {
        service = new RecommendationReasonAsyncService(
                generationService,
                reasonService,
                executor
        );
    }

    @Test
    void onlySubmitsTaskWithoutGeneratingImmediately() {
        service.requestGeneration(TARGET);

        verify(executor).execute(any(Runnable.class));
        verifyNoInteractions(generationService, reasonService);
    }

    @Test
    void generatesAndSavesReasonWhenSubmittedTaskRuns() {
        when(reasonService.isGenerationNeeded(TARGET)).thenReturn(true);
        when(generationService.generate(
                TARGET.bookTitle(),
                TARGET.bookAuthor(),
                TARGET.evidence()
        )).thenReturn(REASON);

        service.requestGeneration(TARGET);
        submittedTask().run();

        var order = inOrder(generationService, reasonService);
        order.verify(reasonService).isGenerationNeeded(TARGET);
        order.verify(generationService).generate(
                TARGET.bookTitle(),
                TARGET.bookAuthor(),
                TARGET.evidence()
        );
        order.verify(reasonService).updateReason(TARGET, REASON);

        verifyNoMoreInteractions(generationService, reasonService);
    }

    @Test
    void doesNotPropagateTaskRejection() {
        doThrow(new RejectedExecutionException("대기열이 가득 찼습니다."))
                .when(executor).execute(any(Runnable.class));

        assertDoesNotThrow(() -> service.requestGeneration(TARGET));

        verifyNoInteractions(generationService, reasonService);
    }

    @Test
    void doesNotSaveWhenGenerationThrowsUnexpectedError() {
        when(reasonService.isGenerationNeeded(TARGET)).thenReturn(true);
        when(generationService.generate(
                TARGET.bookTitle(),
                TARGET.bookAuthor(),
                TARGET.evidence()
        )).thenThrow(new IllegalStateException("예상하지 못한 생성 오류"));

        service.requestGeneration(TARGET);

        assertDoesNotThrow(() -> submittedTask().run());

        verify(reasonService).isGenerationNeeded(TARGET);
        verifyNoMoreInteractions(reasonService);
    }

    @Test
    void doesNotPropagatePersistenceError() {
        when(reasonService.isGenerationNeeded(TARGET)).thenReturn(true);
        when(generationService.generate(
                TARGET.bookTitle(),
                TARGET.bookAuthor(),
                TARGET.evidence()
        )).thenReturn(REASON);

        doThrow(new IllegalStateException("저장 중 오류"))
                .when(reasonService).updateReason(TARGET, REASON);

        service.requestGeneration(TARGET);

        assertDoesNotThrow(() -> submittedTask().run());

        verify(reasonService).isGenerationNeeded(TARGET);
        verify(reasonService).updateReason(TARGET, REASON);
        verifyNoMoreInteractions(reasonService);
    }

    private Runnable submittedTask() {
        verify(executor).execute(taskCaptor.capture());
        return taskCaptor.getValue();
    }

    @Test
    void skipsGenerationWhenTargetIsNoLongerCurrent() {
        when(reasonService.isGenerationNeeded(TARGET)).thenReturn(false);

        service.requestGeneration(TARGET);
        submittedTask().run();

        verify(reasonService).isGenerationNeeded(TARGET);
        verifyNoMoreInteractions(reasonService);
        verifyNoInteractions(generationService);
    }
}