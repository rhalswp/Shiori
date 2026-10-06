package com.shiori.ai.config;

import com.shiori.ai.service.AiReviewBatchService;
import com.shiori.ai.service.AiReviewStateService;
import org.junit.jupiter.api.Test;
import org.springframework.boot.DefaultApplicationArguments;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;

class AiReviewRunnerTest {

    private final AiReviewBatchService batchService =
            mock(AiReviewBatchService.class);

    private final AiReviewStateService stateService =
            mock(AiReviewStateService.class);

    private final AiReviewRunner runner =
            new AiReviewRunner(batchService, stateService);


    @Test
    void runsPendingBooksByDefault() {
        runner.run(new DefaultApplicationArguments());

        verify(batchService).execute(false);
        verifyNoMoreInteractions(batchService);
    }

    @Test
    void runsFailedBooksWhenRetryIsRequested() {
        runner.run(new DefaultApplicationArguments(
                "--ai-review-retry-failed=true"
        ));

        verify(batchService).execute(true);
        verifyNoMoreInteractions(batchService);
    }

    @Test
    void acceptsExplicitFalse() {
        runner.run(new DefaultApplicationArguments(
                "--ai-review-retry-failed=false"
        ));

        verify(batchService).execute(false);
    }

    @Test
    void rejectsMissingRetryValue() {
        assertThrows(IllegalArgumentException.class,
                () -> runner.run(new DefaultApplicationArguments(
                        "--ai-review-retry-failed"
                )));

        verifyNoInteractions(batchService);
    }

    @Test
    void rejectsInvalidRetryValue() {
        assertThrows(IllegalArgumentException.class,
                () -> runner.run(new DefaultApplicationArguments(
                        "--ai-review-retry-failed=yes"
                )));

        verifyNoInteractions(batchService);
    }

    @Test
    void rejectsMultipleRetryValues() {
        assertThrows(IllegalArgumentException.class,
                () -> runner.run(new DefaultApplicationArguments(
                        "--ai-review-retry-failed=true",
                        "--ai-review-retry-failed=false"
                )));

        verifyNoInteractions(batchService);
    }

    @Test
    void runsSpecifiedBookOnly() {
        runner.run(new DefaultApplicationArguments("--ai-review-book-id=12"));

        verify(batchService).execute(false, 12L);
        verifyNoMoreInteractions(batchService);
        verifyNoInteractions(stateService);
    }

    @Test
    void retriesSpecifiedFailedBook() {
        runner.run(new DefaultApplicationArguments(
                "--ai-review-book-id=12",
                "--ai-review-retry-failed=true"
        ));

        verify(batchService).execute(true, 12L);
        verifyNoMoreInteractions(batchService);
    }

    @Test
    void rejectsInvalidOrMissingBookId() {
        for (String option : new String[]{
                "--ai-review-book-id",
                "--ai-review-book-id=",
                "--ai-review-book-id=0",
                "--ai-review-book-id=-1",
                "--ai-review-book-id=abc"
        }) {
            assertThrows(IllegalArgumentException.class,
                    () -> runner.run(new DefaultApplicationArguments(option)));
        }

        verifyNoInteractions(batchService, stateService);
    }

    @Test
    void rejectsMultipleBookIds() {
        assertThrows(IllegalArgumentException.class,
                () -> runner.run(new DefaultApplicationArguments(
                        "--ai-review-book-id=12",
                        "--ai-review-book-id=13"
                )));

        verifyNoInteractions(batchService, stateService);
    }

    @Test
    void rejectsGenerationCombinedWithRecovery() {
        assertThrows(IllegalArgumentException.class,
                () -> runner.run(new DefaultApplicationArguments(
                        "--ai-review-book-id=12",
                        "--ai-review-recover-book-id=13"
                )));

        verifyNoInteractions(batchService, stateService);
    }

    @Test
    void recoversOneBookWithoutRunningGeneration() {
        runner.run(new DefaultApplicationArguments(
                "--ai-review-recover-book-id=12"
        ));

        verify(stateService).fail(
                12L,
                "이전 AI 작업 중단 후 수동 복구"
        );
        verifyNoInteractions(batchService);
    }

    @Test
    void rejectsRecoveryCombinedWithRetry() {
        assertThrows(IllegalArgumentException.class,
                () -> runner.run(new DefaultApplicationArguments(
                        "--ai-review-recover-book-id=12",
                        "--ai-review-retry-failed=true"
                )));

        verifyNoInteractions(batchService, stateService);
    }
}
