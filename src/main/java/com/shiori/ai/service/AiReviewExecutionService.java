package com.shiori.ai.service;

import com.shiori.ai.config.AiReviewProperties;
import com.shiori.ai.dto.response.AiReviewGenerationResponse;
import com.shiori.ai.exception.AiReviewException;
import com.shiori.ai.support.AiReviewRateLimiter;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClientResponseException;
import com.shiori.ai.exception.GeminiQuotaExceededException;

import java.util.Map;

@Service
@RequiredArgsConstructor
@Slf4j
public class AiReviewExecutionService {

    private final AiReviewStateService stateService;
    private final AiReviewGenerationService generationService;
    private final AiReviewPersistenceService persistenceService;
    private final AiReviewRateLimiter rateLimiter;
    private final AiReviewProperties properties;

    @Transactional(propagation = Propagation.NEVER)
    public Result execute(
            Long bookId,
            boolean retryFailed,
            Map<Long, String> emotions
    ) {
        int maxRetries = properties.maxRetries();

        if (maxRetries < 0) {
            throw new IllegalStateException(
                    "AI 최대 재시도 횟수는 0 이상이어야 합니다."
            );
        }

        var claimed = stateService.claim(bookId, retryFailed);

        if (claimed.isEmpty()) {
            log.info("AI 리뷰 생성 제외: bookId={}, 사유=처리 대상 상태가 아님", bookId);
            return Result.SKIPPED;
        }

        AiReviewGenerationTarget target = claimed.orElseThrow();

        try {
            AiReviewGenerationResponse response = generateWithRetry(
                    target,
                    emotions,
                    maxRetries
            );

            if (response.status()
                    == AiReviewGenerationResponse.Status.FAILED) {
                return fail(
                        target,
                        "작품 식별 또는 리뷰 생성에 필요한 정보 부족"
                );
            }

            Long reviewId = persistenceService.createReview(
                    bookId,
                    response
            );

            log.info(
                    "AI 리뷰 생성 결과: bookId={}, title={}, status=SUCCESS, reviewId={}",
                    bookId,
                    target.title(),
                    reviewId
            );

            return Result.SUCCESS;

        } catch (GeminiQuotaExceededException exception) {
            stateService.defer(target);

            log.info(
                    "AI 리뷰 생성 보류: bookId={}, title={}, 사유=공통 호출 한도 초과",
                    target.bookId(),
                    target.title()
            );

            return Result.DEFERRED;

        } catch (RuntimeException exception) {
            // API 응답 본문·연결정보를 그대로 실패 사유에 저장하지 않는다.
            String reason = exception instanceof RestClientResponseException http
                    ? "Gemini API 호출 실패: HTTP " + http.getStatusCode().value()
                    : exception instanceof AiReviewException
                            ? exception.getMessage()
                            : "AI 리뷰 처리 실패: " + exception.getClass().getSimpleName();

            fail(target, reason);

            if (Thread.currentThread().isInterrupted()) {
                throw exception;
            }

            if (isBatchStopError(exception)) {
                return Result.STOPPED;
            }

            return Result.FAILED;
        }
    }

    private Result fail(
            AiReviewGenerationTarget target,
            String reason
    ) {
        stateService.fail(target.bookId(), reason);

        log.info(
                "AI 리뷰 생성 결과: bookId={}, title={}, status=FAILED, message={}",
                target.bookId(),
                target.title(),
                reason
        );

        return Result.FAILED;
    }

    private AiReviewGenerationResponse generateWithRetry(
            AiReviewGenerationTarget target,
            Map<Long, String> emotions,
            int maxRetries
    ) {
        for (int retryCount = 0; ; retryCount++) {
            rateLimiter.awaitPermit();

            try {
                return generationService.generate(
                        target.title(),
                        target.author(),
                        target.isbn(),
                        target.contents(),
                        emotions
                );
            } catch (RuntimeException exception) {
                if (Thread.currentThread().isInterrupted()
                        || retryCount >= maxRetries
                        || !isRetryable(exception)) {
                    throw exception;
                }

                stateService.recordRetry(target.bookId());

                log.info(
                        "AI 리뷰 생성 재시도: bookId={}, 재시도={}/{}",
                        target.bookId(),
                        retryCount + 1,
                        maxRetries
                );
            }
        }
    }

    private boolean isRetryable(RuntimeException exception) {
        if (exception instanceof RestClientResponseException http) {
            return http.getStatusCode().is5xxServerError();
        }

        return exception instanceof ResourceAccessException;
    }

    private boolean isBatchStopError(RuntimeException exception) {
        if (!(exception instanceof RestClientResponseException http)) {
            return false;
        }

        int status = http.getStatusCode().value();

        return status == 400
                || status == 401
                || status == 403
                || status == 404
                || status == 429;
    }

    public enum Result {
        SUCCESS,
        FAILED,
        SKIPPED,
        STOPPED,
        DEFERRED
    }
}
