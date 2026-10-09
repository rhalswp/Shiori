package com.shiori.main.service;

import com.shiori.main.repository.RecommendationRefreshRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.core.task.TaskExecutor;
import org.springframework.scheduling.TaskScheduler;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.util.Optional;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.atomic.AtomicBoolean;

@Slf4j
@Service
public class RecommendationAsyncRefreshService {

    private static final Duration RENEW_INTERVAL = Duration.ofMinutes(1);

    private final RecommendationRefreshRepository refreshRepository;
    private final RecommendationRefreshService refreshService;
    private final RecommendationReasonAsyncService reasonAsyncService;
    private final TaskExecutor executor;
    private final TaskScheduler lockScheduler;

    public RecommendationAsyncRefreshService(
            RecommendationRefreshRepository refreshRepository,
            RecommendationRefreshService refreshService,
            RecommendationReasonAsyncService reasonAsyncService,
            @Qualifier("recommendationExecutor") TaskExecutor executor,
            @Qualifier("recommendationLockScheduler") TaskScheduler lockScheduler
    ) {
        this.refreshRepository = refreshRepository;
        this.refreshService = refreshService;
        this.reasonAsyncService = reasonAsyncService;
        this.executor = executor;
        this.lockScheduler = lockScheduler;
    }

    public void requestRefresh(Long userId) {
        String token = null;
        ScheduledFuture<?> renewal = null;

        try {
            Optional<String> acquired = refreshRepository.tryAcquire(userId);
            if (acquired.isEmpty()) {
                return;
            }

            token = acquired.get();
            String ownedToken = token;
            AtomicBoolean ownershipLost = new AtomicBoolean(false);
            // 대기열에 머무는 동안에도 잠금이 만료되지 않도록 연장
            renewal = lockScheduler.scheduleAtFixedRate(
                    () -> renewLock(userId, ownedToken, ownershipLost),
                    Instant.now().plus(RENEW_INTERVAL),
                    RENEW_INTERVAL
            );

            if (renewal == null) {
                throw new IllegalStateException("잠금 연장 작업을 등록하지 못했습니다.");
            }

            ScheduledFuture<?> scheduledRenewal = renewal;
            executor.execute(() ->
                    refresh(userId, ownedToken, ownershipLost, scheduledRenewal)
            );
        } catch (RuntimeException exception) {
            if (token != null) {
                cleanUp(userId, token, renewal);
            }
            log.warn("개인 추천 갱신 작업을 등록하지 못했습니다: userId={}",
                    userId, exception);
        }
    }

    private void refresh(
            Long userId,
            String token,
            AtomicBoolean ownershipLost,
            ScheduledFuture<?> renewal
    ) {
        try {
            if (ownershipLost.get() || !refreshRepository.renew(userId, token)) {
                return;
            }

            Optional<String> version =
                    refreshRepository.findRefreshVersion(userId);

            Optional<RecommendationRefreshService.ReasonTarget> reasonTarget =
                    refreshService.refresh(userId, token, version);

            // 생성 중 새 변경 요청이 생겼다면 표시를 유지하고 문구 생성도 생략
            if (!ownershipLost.get()) {
                boolean unchanged = version
                        .map(value -> refreshRepository.clearIfUnchanged(userId, value))
                        .orElseGet(() ->
                                refreshRepository.findRefreshVersion(userId).isEmpty()
                        );

                if (unchanged && !ownershipLost.get()) {
                    reasonTarget.ifPresent(reasonAsyncService::requestGeneration);
                }
            }
        } catch (RuntimeException exception) {
            log.warn("개인 추천 재생성에 실패했습니다: userId={}",
                    userId, exception);
        } finally {
            cleanUp(userId, token, renewal);
        }
    }

    private void renewLock(
            Long userId,
            String token,
            AtomicBoolean ownershipLost
    ) {
        if (ownershipLost.get()) {
            return;
        }

        try {
            if (!refreshRepository.renew(userId, token)) {
                ownershipLost.set(true);
            }
        } catch (RuntimeException exception) {
            ownershipLost.set(true);
            log.warn("개인 추천 갱신 잠금을 연장하지 못했습니다: userId={}",
                    userId, exception);
        }
    }

    private void cleanUp(
            Long userId,
            String token,
            ScheduledFuture<?> renewal
    ) {
        if (renewal != null) {
            renewal.cancel(false);
        }

        try {
            refreshRepository.release(userId, token);
        } catch (RuntimeException exception) {
            log.warn("개인 추천 갱신 잠금을 해제하지 못했습니다: userId={}",
                    userId, exception);
        }
    }
}
