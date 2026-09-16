package com.shiori.meta.dto.response;

import java.util.List;

public record EmotionListResponse(
        List<EmotionResponse> emotions
) {
}