package com.shiori.main.service;

import com.shiori.global.exception.BusinessException;
import com.shiori.global.exception.ErrorCode;
import com.shiori.main.entity.UserRecommendation;
import com.shiori.main.repository.UserRecommendationRepository;
import com.shiori.user.entity.User;
import com.shiori.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;

@Service
@RequiredArgsConstructor
public class RecommendationRefreshService {

    private final UserRepository userRepository;
    private final UserRecommendationRepository recommendationRepository;
    private final RecommendationRankingService rankingService;

    @Transactional
    public void refresh(Long userId) {
        User user = userRepository.findByIdForUpdate(userId)
                .filter(found -> found.getDeletedAt() == null)
                .orElseThrow(() -> new BusinessException(ErrorCode.USER_NOT_FOUND));

        RecommendationRankingService.RankingResult result =
                rankingService.rankTop10(userId);

        OffsetDateTime generatedAt = OffsetDateTime.now(ZoneOffset.UTC);
        List<UserRecommendation> recommendations = result.books().stream()
                .map(scored -> UserRecommendation.create(
                        user,
                        scored.book(),
                        scored.score(),
                        result.strategy(),
                        generatedAt
                ))
                .toList();

        recommendationRepository.deleteByUserId(userId);
        recommendationRepository.saveAll(recommendations);
    }
}