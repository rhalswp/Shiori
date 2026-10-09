package com.shiori.main.service;

import com.shiori.main.entity.UserRecommendation;
import com.shiori.main.repository.RecommendationRefreshRepository;
import com.shiori.main.repository.UserRecommendationRepository;
import com.shiori.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Objects;

@Service
@RequiredArgsConstructor
public class RecommendationReasonService {

    private final UserRepository userRepository;
    private final UserRecommendationRepository recommendationRepository;
    private final RecommendationRefreshRepository refreshRepository;

    @Transactional
    public boolean updateReason(
            RecommendationRefreshService.ReasonTarget target,
            String reason
    ) {
        if (reason == null || reason.isBlank()
                || UserRecommendation.DEFAULT_REASON.equals(reason.strip())) {
            return false;
        }

        // 추천 교체와 문구 저장이 동시에 진행되지 않도록 같은 사용자 잠금 사용
        var user = userRepository.findByIdForUpdate(target.userId());

        if (user.isEmpty() || user.get().getDeletedAt() != null) {
            return false;
        }

        if (refreshRepository.findRefreshVersion(target.userId()).isPresent()) {
            return false;
        }

        var current = recommendationRepository.findStoredEligibleByUserId(
                target.userId(),
                PageRequest.of(0, 1)
        ).stream().findFirst();

        if (current.isEmpty()) {
            return false;
        }

        UserRecommendation recommendation = current.get();

        if (!matchesCurrentRecommendation(recommendation, target)) {
            return false;
        }

        recommendation.updateReason(reason);

        // 저장 도중 새 변경 표시를 발견하면 문구 변경도 롤백
        if (refreshRepository.findRefreshVersion(target.userId()).isPresent()) {
            throw new IllegalStateException(
                    "추천 문구 저장 중 추천 갱신 요청이 발생했습니다."
            );
        }

        return true;
    }

    private boolean matchesCurrentRecommendation(
            UserRecommendation recommendation,
            RecommendationRefreshService.ReasonTarget target
    ) {
        return Objects.equals(
                recommendation.getBook().getId(),
                target.bookId()
        ) && recommendation.getGeneratedAt().isEqual(target.generatedAt())
                && recommendation.getExpiresAt().isAfter(
                OffsetDateTime.now(ZoneOffset.UTC)
        )
                && UserRecommendation.DEFAULT_REASON.equals(
                recommendation.getReason()
        );
    }

    @Transactional(readOnly = true)
    public boolean isGenerationNeeded(
            RecommendationRefreshService.ReasonTarget target
    ) {
        if (userRepository.findByIdAndDeletedAtIsNull(
                target.userId()
        ).isEmpty()) {
            return false;
        }

        if (refreshRepository.findRefreshVersion(
                target.userId()
        ).isPresent()) {
            return false;
        }

        return recommendationRepository.findStoredEligibleByUserId(
                        target.userId(),
                        PageRequest.of(0, 1)
                ).stream()
                .findFirst()
                .map(recommendation ->
                        matchesCurrentRecommendation(recommendation, target)
                )
                .orElse(false);
    }
}