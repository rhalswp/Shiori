package com.shiori.main.service;

import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;

@Component
public class RecommendationScoreCalculator {

    public BigDecimal calculate(
            boolean genreMatches,
            double emotionSimilarity,
            double averageRating,
            int reviewCount,
            int maxReviewCount
    ) {
        double genreScore = genreMatches ? 1.0 : 0.0;
        double emotionScore = Math.max(0.0, Math.min(1.0, emotionSimilarity));
        double ratingScore = Math.max(0.0, Math.min(1.0, averageRating / 10.0));
        double reviewScore = maxReviewCount == 0
                ? 0.0
                : (double) reviewCount / maxReviewCount;

        double score =
                0.35 * genreScore
                        + 0.35 * emotionScore
                        + 0.20 * ratingScore
                        + 0.10 * reviewScore;

        return BigDecimal.valueOf(score).setScale(4, RoundingMode.HALF_UP);
    }
}