package com.shiori.main.service;

import org.springframework.stereotype.Component;

import java.util.Map;

@Component
public class EmotionSimilarityCalculator {

    public double calculate(
            Map<Long, Double> userEmotions,
            Map<Long, Double> bookEmotions
    ) {
        if (userEmotions.isEmpty() || bookEmotions.isEmpty()) {
            return 0.0;
        }

        double dotProduct = 0.0;
        double userMagnitudeSquared = 0.0;
        double bookMagnitudeSquared = 0.0;

        for (Map.Entry<Long, Double> entry : userEmotions.entrySet()) {
            double userScore = entry.getValue();
            double bookScore = bookEmotions.getOrDefault(entry.getKey(), 0.0);

            dotProduct += userScore * bookScore;
            userMagnitudeSquared += userScore * userScore;
        }

        for (double bookScore : bookEmotions.values()) {
            bookMagnitudeSquared += bookScore * bookScore;
        }

        if (userMagnitudeSquared == 0.0 || bookMagnitudeSquared == 0.0) {
            return 0.0;
        }

        return dotProduct
                / (Math.sqrt(userMagnitudeSquared) * Math.sqrt(bookMagnitudeSquared));
    }
}