package com.shiori.main.service;

import com.shiori.ai.service.AiRecommendationGenerationService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.core.task.TaskExecutor;
import org.springframework.stereotype.Service;

@Slf4j
@Service
public class RecommendationReasonAsyncService {

    private final AiRecommendationGenerationService generationService;
    private final RecommendationReasonService reasonService;
    private final TaskExecutor executor;

    public RecommendationReasonAsyncService(
            AiRecommendationGenerationService generationService,
            RecommendationReasonService reasonService,
            @Qualifier("recommendationExecutor") TaskExecutor executor
    ) {
        this.generationService = generationService;
        this.reasonService = reasonService;
        this.executor = executor;
    }

    public void requestGeneration(
            RecommendationRefreshService.ReasonTarget target
    ) {
        try {
            executor.execute(() -> generateAndSave(target));
        } catch (RuntimeException exception) {
            // 대기열 등록에 실패해도 기본 문구로 추천 제공
            log.warn(
                    "추천 문구 작업 등록 실패: userId={}, bookId={}, type={}",
                    target.userId(),
                    target.bookId(),
                    exception.getClass().getSimpleName()
            );
        }
    }

    private void generateAndSave(
            RecommendationRefreshService.ReasonTarget target
    ) {
        try {
            // 대기 중 추천이 바뀌었거나 이미 문구가 보충됐다면 호출 생략
            if (!reasonService.isGenerationNeeded(target)) {
                return;
            }

            // 외부 API 호출 중에는 DB 트랜잭션을 유지하지 않음
            String reason = generationService.generate(
                    target.bookTitle(),
                    target.bookAuthor(),
                    target.evidence()
            );

            // 현재 추천과 일치할 때만 별도 트랜잭션에서 문구 반영
            reasonService.updateReason(target, reason);
        } catch (RuntimeException exception) {
            // 문구 보충 실패가 이미 저장된 추천에 영향을 주지 않도록 함
            log.warn(
                    "추천 문구 보충 실패: userId={}, bookId={}, type={}",
                    target.userId(),
                    target.bookId(),
                    exception.getClass().getSimpleName()
            );
        }
    }
}