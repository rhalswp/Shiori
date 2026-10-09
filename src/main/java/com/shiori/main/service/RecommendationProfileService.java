package com.shiori.main.service;

import com.shiori.main.repository.RecommendationProfileRepository;
import com.shiori.review.entity.ReviewStatus;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

import com.shiori.main.entity.RecommendationStrategy;
import com.shiori.main.repository.RecommendationHistoryRepository;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class RecommendationProfileService {

    private final RecommendationProfileRepository profileRepository;
    private final RecommendationHistoryRepository historyRepository;
    private final RecommendationStrategyService strategyService;

    public RecommendationProfile load(Long userId) {
        Set<Long> genreIds = new HashSet<>(
                profileRepository.findPreferredGenreIds(userId)
        );

        Map<Long, Double> emotionVector = new HashMap<>();
        for (Long emotionId : profileRepository.findPreferredEmotionIds(userId)) {
            emotionVector.put(emotionId, 1.0);
        }

        long reviewCount = profileRepository.countPublishedReviews(
                userId, ReviewStatus.PUBLISHED
        );

        if (reviewCount > 0) {
            for (RecommendationProfileRepository.EmotionFrequency frequency
                    : profileRepository.countSelectedReviewEmotions(
                    userId, ReviewStatus.PUBLISHED
            )) {
                double reviewRatio =
                        (double) frequency.getSelectionCount() / reviewCount;
                emotionVector.merge(
                        frequency.getEmotionId(),
                        reviewRatio,
                        Double::sum
                );
            }
        }

        if (strategyService.resolve(userId)
                .filter(strategy -> strategy == RecommendationStrategy.PERSONAL)
                .isPresent()) {

            genreIds.addAll(historyRepository.findReadGenreIds(userId));

            for (RecommendationHistoryRepository.ReadEmotionScore readEmotion
                    : historyRepository.findReadEmotionScores(userId)) {
                emotionVector.merge(
                        readEmotion.getEmotionId(),
                        readEmotion.getAverageScore().doubleValue(),
                        Double::sum
                );
            }
        }

        return new RecommendationProfile(
                Set.copyOf(genreIds),
                Map.copyOf(emotionVector)
        );
    }

    public record RecommendationProfile(
            Set<Long> genreIds,
            Map<Long, Double> emotionVector
    ) {
    }
}