package com.shiori.ai.service;

import com.shiori.ai.config.AiReviewProperties;
import com.shiori.ai.dto.response.AiReviewGenerationResponse;
import com.shiori.ai.exception.AiReviewException;
import com.shiori.ai.exception.GeminiQuotaExceededException;
import com.shiori.ai.support.AiReviewRateLimiter;
import com.shiori.book.entity.BookAnalysisStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.ResourceAccessException;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AiReviewExecutionServiceTest {

    private static final Map<Long, String> EMOTIONS =
            Map.of(1L, "위로");

    private static final AiReviewGenerationTarget TARGET =
            new AiReviewGenerationTarget(
                    12L,
                    "데미안",
                    "헤르만 헤세",
                    "9788937460449",
                    "테스트 책소개",
                    BookAnalysisStatus.PENDING,
                    null
            );

    @Mock
    private AiReviewStateService stateService;

    @Mock
    private AiReviewGenerationService generationService;

    @Mock
    private AiReviewPersistenceService persistenceService;

    @Mock
    private AiReviewRateLimiter rateLimiter;

    @Mock
    private AiReviewProperties properties;

    private AiReviewExecutionService service;

    @BeforeEach
    void setUp() {
        when(properties.maxRetries()).thenReturn(1);

        service = new AiReviewExecutionService(
                stateService,
                generationService,
                persistenceService,
                rateLimiter,
                properties
        );
    }

    @Test
    void savesSuccessfulResultAfterWaitingForPermit() {
        stubClaim();
        var response = successResponse();
        stubGeneration(response);

        when(persistenceService.createReview(12L, response))
                .thenReturn(100L);

        assertThat(service.execute(12L, false, EMOTIONS))
                .isEqualTo(AiReviewExecutionService.Result.SUCCESS);

        var order = inOrder(
                stateService,
                rateLimiter,
                generationService,
                persistenceService
        );

        order.verify(stateService).claim(12L, false);
        order.verify(rateLimiter).awaitPermit();
        order.verify(generationService).generate(
                TARGET.title(),
                TARGET.author(),
                TARGET.isbn(),
                TARGET.contents(),
                EMOTIONS
        );
        order.verify(persistenceService)
                .createReview(12L, response);

        verify(stateService, never()).fail(anyLong(), anyString());
    }

    @Test
    void recordsModelFailureWithoutSavingReview() {
        stubClaim();
        stubGeneration(new AiReviewGenerationResponse(
                AiReviewGenerationResponse.Status.FAILED,
                null,
                null,
                null,
                List.of(),
                List.of()
        ));

        assertThat(service.execute(12L, false, EMOTIONS))
                .isEqualTo(AiReviewExecutionService.Result.FAILED);

        verify(stateService).fail(
                12L,
                "작품 식별 또는 리뷰 생성에 필요한 정보 부족"
        );

        verifyNoInteractions(persistenceService);
    }

    @Test
    void recordsFailureAfterPersistenceThrows() {
        stubClaim();
        var response = successResponse();
        stubGeneration(response);

        when(persistenceService.createReview(12L, response))
                .thenThrow(new IllegalStateException("저장 실패"));

        assertThat(service.execute(12L, false, EMOTIONS))
                .isEqualTo(AiReviewExecutionService.Result.FAILED);

        var order = inOrder(persistenceService, stateService);
        order.verify(persistenceService).createReview(12L, response);
        order.verify(stateService).fail(
                12L,
                "AI 리뷰 처리 실패: IllegalStateException"
        );
    }

    @Test
    void skipsBookWithoutCallingApiOrPersistence() {
        when(stateService.claim(12L, false))
                .thenReturn(Optional.empty());

        assertThat(service.execute(12L, false, EMOTIONS))
                .isEqualTo(AiReviewExecutionService.Result.SKIPPED);

        verifyNoInteractions(
                rateLimiter,
                generationService,
                persistenceService
        );
        verify(stateService, never()).fail(anyLong(), anyString());
    }

    @Test
    void recordsSafeValidationReasonWithoutReplacingItWithExceptionName() {
        stubClaim();
        String reason = "리뷰 본문은 500~800자여야 합니다. 현재=429자";

        when(generationService.generate(
                TARGET.title(),
                TARGET.author(),
                TARGET.isbn(),
                TARGET.contents(),
                EMOTIONS
        )).thenThrow(new AiReviewException(reason));

        assertThat(service.execute(12L, false, EMOTIONS))
                .isEqualTo(AiReviewExecutionService.Result.FAILED);

        verify(stateService).fail(12L, reason);
        verify(stateService, never()).recordRetry(anyLong());
        verifyNoInteractions(persistenceService);
    }

    private void stubClaim() {
        when(stateService.claim(12L, false))
                .thenReturn(Optional.of(TARGET));
    }

    private void stubGeneration(AiReviewGenerationResponse response) {
        when(generationService.generate(
                TARGET.title(),
                TARGET.author(),
                TARGET.isbn(),
                TARGET.contents(),
                EMOTIONS
        )).thenReturn(response);
    }

    private AiReviewGenerationResponse successResponse() {
        return new AiReviewGenerationResponse(
                AiReviewGenerationResponse.Status.SUCCESS,
                "테스트 제목",
                "테스트 본문",
                (short) 8,
                List.of(1L),
                List.of()
        );
    }

    @Test
    void retriesConnectionFailureAndThenSavesSuccess() {
        stubClaim();
        var response = successResponse();

        when(generationService.generate(
                TARGET.title(),
                TARGET.author(),
                TARGET.isbn(),
                TARGET.contents(),
                EMOTIONS
        ))
                .thenThrow(new ResourceAccessException("연결 실패"))
                .thenReturn(response);

        when(persistenceService.createReview(12L, response))
                .thenReturn(100L);

        assertThat(service.execute(12L, false, EMOTIONS))
                .isEqualTo(AiReviewExecutionService.Result.SUCCESS);

        verify(rateLimiter, times(2)).awaitPermit();
        verify(stateService).recordRetry(12L);
        verify(persistenceService).createReview(12L, response);
        verify(stateService, never()).fail(anyLong(), anyString());
    }

    @Test
    void recordsFailureAfterRetryLimitIsExhausted() {
        stubClaim();

        when(generationService.generate(
                TARGET.title(),
                TARGET.author(),
                TARGET.isbn(),
                TARGET.contents(),
                EMOTIONS
        )).thenThrow(new ResourceAccessException("연결 실패"));

        assertThat(service.execute(12L, false, EMOTIONS))
                .isEqualTo(AiReviewExecutionService.Result.FAILED);

        verify(generationService, times(2)).generate(
                TARGET.title(),
                TARGET.author(),
                TARGET.isbn(),
                TARGET.contents(),
                EMOTIONS
        );
        verify(rateLimiter, times(2)).awaitPermit();
        verify(stateService).recordRetry(12L);
        verify(stateService).fail(
                12L,
                "AI 리뷰 처리 실패: ResourceAccessException"
        );
        verifyNoInteractions(persistenceService);
    }

    @Test
    void doesNotRetryRateLimitError() {
        stubClaim();

        when(generationService.generate(
                TARGET.title(),
                TARGET.author(),
                TARGET.isbn(),
                TARGET.contents(),
                EMOTIONS
        )).thenThrow(new HttpClientErrorException(
                HttpStatus.TOO_MANY_REQUESTS
        ));

        assertThat(service.execute(12L, false, EMOTIONS))
                .isEqualTo(AiReviewExecutionService.Result.STOPPED);

        verify(generationService).generate(
                TARGET.title(),
                TARGET.author(),
                TARGET.isbn(),
                TARGET.contents(),
                EMOTIONS
        );
        verify(rateLimiter).awaitPermit();
        verify(stateService, never()).recordRetry(anyLong());
        verify(stateService).fail(
                12L,
                "Gemini API 호출 실패: HTTP 429"
        );
        verifyNoInteractions(persistenceService);
    }

    @Test
    void stopsBatchForAuthenticationAndPermissionErrors() {
        stubClaim();

        for (HttpStatus status : new HttpStatus[]{
                HttpStatus.UNAUTHORIZED,
                HttpStatus.FORBIDDEN
        }) {
            doThrow(new HttpClientErrorException(status))
                    .when(generationService)
                    .generate(
                            TARGET.title(),
                            TARGET.author(),
                            TARGET.isbn(),
                            TARGET.contents(),
                            EMOTIONS
                    );

            assertThat(service.execute(12L, false, EMOTIONS))
                    .isEqualTo(AiReviewExecutionService.Result.STOPPED);

            verify(stateService).fail(
                    12L,
                    "Gemini API 호출 실패: HTTP " + status.value()
            );
        }

        verify(stateService, never()).recordRetry(anyLong());
        verifyNoInteractions(persistenceService);
    }

    @Test
    void defersBookWithoutRecordingFailureWhenQuotaIsExceeded() {
        stubClaim();

        when(generationService.generate(
                TARGET.title(),
                TARGET.author(),
                TARGET.isbn(),
                TARGET.contents(),
                EMOTIONS
        )).thenThrow(new GeminiQuotaExceededException());

        assertThat(service.execute(12L, false, EMOTIONS))
                .isEqualTo(AiReviewExecutionService.Result.DEFERRED);

        verify(stateService).defer(TARGET);
        verify(stateService, never()).fail(anyLong(), anyString());
        verify(stateService, never()).recordRetry(anyLong());

        verify(generationService, times(1)).generate(
                TARGET.title(),
                TARGET.author(),
                TARGET.isbn(),
                TARGET.contents(),
                EMOTIONS
        );
        verifyNoMoreInteractions(generationService);
        verifyNoInteractions(persistenceService);
    }
}
