package com.shiori.main.service;

import com.shiori.global.exception.BusinessException;
import com.shiori.global.exception.ErrorCode;
import com.shiori.main.entity.UserRecommendation;
import com.shiori.main.repository.RecommendationRefreshRepository;
import com.shiori.main.repository.UserRecommendationRepository;
import com.shiori.user.entity.User;
import com.shiori.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class RecommendationRefreshService {

    private final UserRepository userRepository;
    private final UserRecommendationRepository recommendationRepository;
    private final RecommendationRankingService rankingService;
    private final RecommendationRefreshRepository refreshRepository;

    @Transactional
    public Optional<ReasonTarget> refresh(
            Long userId,
            String token,
            Optional<String> version
    ) {
        User user = userRepository.findByIdForUpdate(userId)
                .filter(found -> found.getDeletedAt() == null)
                .orElseThrow(() -> new BusinessException(ErrorCode.USER_NOT_FOUND));

        validateRefreshState(userId, token, version);

        Optional<RecommendationRankingService.RankingResult> ranked =
                rankingService.rankTop10(userId);

        // 계산 중 잠금이나 선호 정보가 바뀌었다면 기존 추천을 교체하지 않음
        validateRefreshState(userId, token, version);

        if (ranked.isEmpty() || ranked.get().books().isEmpty()) {
            recommendationRepository.deleteByUserId(userId);
            validateRefreshState(userId, token, version);
            return Optional.empty();
        }

        RecommendationRankingService.RankingResult result = ranked.get();
        OffsetDateTime generatedAt = OffsetDateTime.now(ZoneOffset.UTC)
                .truncatedTo(ChronoUnit.MICROS);

        List<UserRecommendation> recommendations = result.books().stream()
                .map(scored -> UserRecommendation.create(
                        user,
                        scored.book(),
                        scored.score(),
                        result.strategy(),
                        generatedAt
                ))
                .toList();

        // 교체 과정에서 변경을 감지하면 트랜잭션을 롤백
        validateRefreshState(userId, token, version);

        recommendationRepository.deleteByUserId(userId);
        recommendationRepository.saveAll(recommendations);

        // 교체 과정에서 변경을 감지하면 트랜잭션을 롤백
        validateRefreshState(userId, token, version);

        RecommendationRankingService.ScoredBook first =
                result.books().getFirst();

        // 비동기 작업에는 엔티티 대신 선정 당시의 값만 전달
        return Optional.of(new ReasonTarget(
                userId,
                first.book().getId(),
                first.book().getTitle(),
                first.book().getAuthor(),
                generatedAt,
                first.evidence()
        ));
    }

    private void validateRefreshState(
            Long userId,
            String token,
            Optional<String> version
    ) {
        if (!refreshRepository.renew(userId, token)) {
            throw new IllegalStateException(
                    "개인 추천 갱신 잠금의 소유권을 잃었습니다."
            );
        }

        if (!refreshRepository.findRefreshVersion(userId).equals(version)) {
            throw new IllegalStateException(
                    "개인 추천 생성 중 선호 정보가 변경됐습니다."
            );
        }
    }

    public record ReasonTarget(
            Long userId,
            Long bookId,
            String bookTitle,
            String bookAuthor,
            OffsetDateTime generatedAt,
            List<String> evidence
    ) {
        public ReasonTarget {
            evidence = List.copyOf(evidence);
        }
    }
}
