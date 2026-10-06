package com.shiori.ai.client;

import com.shiori.ai.config.AiReviewProperties;
import com.shiori.ai.dto.response.GeminiResponse;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.List;
import java.util.Map;

@Component
public class GeminiClient {

    private final RestClient restClient;
    private final AiReviewProperties properties;

    public GeminiClient(
            @Qualifier("geminiRestClient")
            RestClient restClient,
            AiReviewProperties properties
    ) {
        this.restClient = restClient;
        this.properties = properties;
    }

    public GeminiResponse generate(String prompt) {
        if (!properties.enabled()) {
            throw new IllegalStateException(
                    "AI 리뷰 생성 기능이 비활성화되어 있습니다."
            );
        }

        if (properties.apiKey() == null
                || properties.apiKey().isBlank()
                || properties.model() == null
                || properties.model().isBlank()) {
            throw new IllegalStateException(
                    "Gemini API 키와 모델을 설정해 주세요."
            );
        }

        if (prompt == null || prompt.isBlank()) {
            throw new IllegalArgumentException(
                    "AI 리뷰 생성 프롬프트가 없습니다."
            );
        }

        Map<String, Object> request = Map.of(
                "contents", List.of(
                        Map.of(
                                "role", "user",
                                "parts", List.of(
                                        Map.of("text", prompt)
                                )
                        )
                ),
                "generationConfig", Map.of(
                        "responseMimeType", "application/json"
                )
        );

        return restClient.post()
                .uri(
                        "/v1beta/models/{model}:generateContent",
                        properties.model()
                )
                .header(
                        "x-goog-api-key",
                        properties.apiKey()
                )
                .body(request)
                .retrieve()
                .body(GeminiResponse.class);
    }
}
