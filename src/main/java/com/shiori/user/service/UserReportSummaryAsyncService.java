package com.shiori.user.service;

import com.shiori.ai.service.AiUserReportSummaryService;
import com.shiori.user.repository.UserReportGenerationRepository;
import com.shiori.user.service.UserReportStorageService.StoredReport;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.core.task.TaskExecutor;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClientResponseException;

@Slf4j
@Service
public class UserReportSummaryAsyncService {

    private final UserReportGenerationRepository generationRepository;
    private final UserReportStorageService storageService;
    private final AiUserReportSummaryService summaryService;
    private final TaskExecutor executor;

    public UserReportSummaryAsyncService(
            UserReportGenerationRepository generationRepository,
            UserReportStorageService storageService,
            AiUserReportSummaryService summaryService,
            @Qualifier("userReportExecutor") TaskExecutor executor
    ) {
        this.generationRepository = generationRepository;
        this.storageService = storageService;
        this.summaryService = summaryService;
        this.executor = executor;
    }

    public void requestGeneration(StoredReport target) {
        String token = null;
        try {
            if (target.report().aiComment() != null || generationRepository.isRetryBlocked(target.id())) {
                return;
            }
            var acquired = generationRepository.tryAcquire(target.id());
            if (acquired.isEmpty()) {
                return;
            }
            token = acquired.get();
            String ownedToken = token;
            executor.execute(() -> generate(target, ownedToken));
        } catch (RuntimeException exception) {
            if (token != null) {
                release(target.id(), token);
            }
            log.warn("독서 성향 리포트 작업 등록 실패: reportId={}, type={}",
                    target.id(), exception.getClass().getSimpleName());
        }
    }

    private void generate(StoredReport target, String token) {
        try {
            if (generationRepository.isRetryBlocked(target.id())
                    || !generationRepository.isOwner(target.id(), token)
                    || !storageService.isCurrent(target.userId(), target.id())) {
                return;
            }
            // 통계 저장 트랜잭션이 끝난 뒤 외부 AI를 호출해 DB 잠금을 오래 유지하지 않음
            String comment = summaryService.generate(target.report());
            boolean reflected = generationRepository.isOwner(target.id(), token)
                    && storageService.updateComment(target.userId(), target.id(), comment);
            log.info("독서 성향 리포트 해석 처리 완료: reportId={}, reflected={}", target.id(), reflected);
        } catch (RuntimeException exception) {
            try {
                if (generationRepository.isOwner(target.id(), token)) {
                    // 대기는 스냅샷 ID별로 기록해 새 리포트의 생성을 막지 않음
                    generationRepository.blockRetry(target.id());
                }
            } catch (RuntimeException retryError) {
                log.warn("독서 성향 리포트 재시도 대기 기록 실패: reportId={}", target.id());
            }
            String reason = exception instanceof RestClientResponseException http
                    ? "HTTP " + http.getStatusCode().value() : exception.getClass().getSimpleName();
            log.warn("독서 성향 리포트 해석 생성 실패: reportId={}, reason={}", target.id(), reason);
        } finally {
            release(target.id(), token);
        }
    }

    private void release(Long reportId, String token) {
        try {
            generationRepository.release(reportId, token);
        } catch (RuntimeException exception) {
            log.warn("독서 성향 리포트 잠금 해제 실패: reportId={}", reportId);
        }
    }
}
