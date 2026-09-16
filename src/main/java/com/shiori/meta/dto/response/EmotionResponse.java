package com.shiori.meta.dto.response;

import com.shiori.emotion.entity.Emotion;

public record EmotionResponse(
        Long id,
        String name,
        Integer displayOrder
) {

    public static EmotionResponse from(Emotion emotion) {
        return new EmotionResponse(
                emotion.getId(),
                emotion.getName(),
                emotion.getDisplayOrder()
        );
    }
}