package com.shiori.ai.dto.response;

import java.math.BigDecimal;
import java.util.List;

public record AiReviewGenerationResponse(
        Status status,
        String title,
        String content,
        Short rating,
        List<Long> emotionIds,
        List<EmotionScore> emotionScores
) {

    public enum Status {
        SUCCESS,
        FAILED
    }

    public record EmotionScore(
            Long emotionId,
            BigDecimal score
    ) {
    }
}
