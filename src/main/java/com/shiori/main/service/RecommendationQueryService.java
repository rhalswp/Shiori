package com.shiori.main.service;

import com.shiori.global.exception.BusinessException;
import com.shiori.global.exception.ErrorCode;
import com.shiori.main.entity.UserRecommendation;
import com.shiori.main.repository.RecommendationEmptyCacheRepository;
import com.shiori.main.repository.RecommendationRefreshRepository;
import com.shiori.main.repository.UserRecommendationRepository;
import com.shiori.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;


import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Optional;

@Slf4j
@Service
@RequiredArgsConstructor
public class RecommendationQueryService {

    private final UserRepository userRepository;
    private final UserRecommendationRepository recommendationRepository;
    private final RecommendationRefreshService refreshService;
    private final RecommendationAsyncRefreshService asyncRefreshService;
    private final RecommendationEmptyCacheRepository emptyCacheRepository;
    private final RecommendationRefreshRepository refreshRepository;
    private final RecommendationReasonAsyncService reasonAsyncService;

    public Optional<UserRecommendation> findHeroRecommendation(Long userId) {
        userRepository.findByIdAndDeletedAtIsNull(userId)
                .orElseThrow(() -> new BusinessException(
                        ErrorCode.USER_NOT_FOUND
                ));

        Optional<UserRecommendation> cached = findFirstStored(userId);

        if (cached.isPresent()) {
            requestRefreshIfNeeded(userId, cached.get());
            return cached;
        }

        return createInitialRecommendation(userId);
    }

    private void requestRefreshIfNeeded(Long userId, UserRecommendation recommendation) {
        boolean refreshNeeded = !recommendation.getExpiresAt().isAfter(
                OffsetDateTime.now(ZoneOffset.UTC)
        );

        try {
            emptyCacheRepository.clear(userId);
        } catch (RuntimeException exception) {
            log.warn("개인 추천 빈 결과 캐시를 해제하지 못했습니다: userId={}",
                    userId, exception);
        }

        try {
            refreshNeeded |= refreshRepository.findRefreshVersion(userId).isPresent();
        } catch (RuntimeException exception) {
            log.warn("개인 추천 갱신 상태를 조회하지 못했습니다: userId={}",
                    userId, exception);
        }

        // 갱신 요청이 실패해도 DB에서 조회한 기존 추천은 그대로 반환
        if (refreshNeeded) {
            try {
                asyncRefreshService.requestRefresh(userId);
            } catch (RuntimeException exception) {
                log.warn("개인 추천 갱신을 요청하지 못했습니다: userId={}",
                        userId, exception);
            }
        }
    }

    private Optional<UserRecommendation> createInitialRecommendation(Long userId) {
        Optional<String> acquired;
        try {
            if (emptyCacheRepository.exists(userId)
                    && refreshRepository.findRefreshVersion(userId).isEmpty()) {
                return Optional.empty();
            }
            acquired = refreshRepository.tryAcquire(userId);
        } catch (RuntimeException exception) {
            // Redis 장애 시 잠금 없이 생성하지 않고 다음 요청에서 재시도
            log.warn("개인 추천 최초 생성 잠금을 확인하지 못했습니다: userId={}",
                    userId, exception);
            return findFirstStored(userId);
        }

        if (acquired.isEmpty()) {
            return findFirstStored(userId);
        }

        String token = acquired.get();
        try {
            // 다른 요청이 먼저 생성했으면 잠금 획득 후 다시 계산하지 않음
            Optional<UserRecommendation> existing = findFirstStored(userId);
            if (existing.isPresent()) {
                return existing;
            }

            Optional<String> version = refreshRepository.findRefreshVersion(userId);
            if (version.isEmpty() && emptyCacheRepository.exists(userId)) {
                return Optional.empty();
            }

            Optional<RecommendationRefreshService.ReasonTarget> reasonTarget =
                    refreshService.refresh(userId, token, version);

            Optional<UserRecommendation> refreshed = findFirstStored(userId);

            boolean unchanged = finishInitialRefresh(
                    userId,
                    version,
                    refreshed.isEmpty()
            );

            // 새로운 변경 요청이 없을 때만 선정 당시 근거로 문구 생성
            if (unchanged) {
                reasonTarget.ifPresent(reasonAsyncService::requestGeneration);
            }

            return refreshed;

        } catch (BusinessException exception) {
            throw exception;
        } catch (RuntimeException exception) {
            log.warn("개인 추천 최초 생성에 실패했습니다: userId={}", userId, exception);
            return findFirstStored(userId);
        } finally {
            try {
                refreshRepository.release(userId, token);
            } catch (RuntimeException exception) {
                log.warn("개인 추천 최초 생성 잠금을 해제하지 못했습니다: userId={}",
                        userId, exception);
            }
        }
    }

    private boolean finishInitialRefresh(
            Long userId,
            Optional<String> version,
            boolean empty
    ) {
        try {
            // 처리한 변경 표시만 지우고 새 변경 요청은 유지
            boolean unchanged = version
                    .map(value -> refreshRepository.clearIfUnchanged(userId, value))
                    .orElseGet(() ->
                            refreshRepository.findRefreshVersion(userId).isEmpty()
                    );

            if (empty && unchanged) {
                emptyCacheRepository.mark(userId);
            } else {
                emptyCacheRepository.clear(userId);
            }

            return unchanged;
        } catch (RuntimeException exception) {
            log.warn(
                    "개인 추천 최초 생성 후 캐시를 정리하지 못했습니다: userId={}",
                    userId,
                    exception
            );
            return false;
        }
    }

    private Optional<UserRecommendation> findFirstStored(Long userId) {
        return recommendationRepository.findStoredEligibleByUserId(
                userId,
                PageRequest.of(0, 1)
        ).stream().findFirst();
    }
}
