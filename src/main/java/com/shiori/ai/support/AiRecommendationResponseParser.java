package com.shiori.ai.support;

import com.shiori.ai.dto.response.GeminiResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.DeserializationFeature;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.util.Objects;
import java.util.stream.Collectors;

@Component
@RequiredArgsConstructor
public class AiRecommendationResponseParser {

    private static final int MAX_REASON_LENGTH = 200;
    private static final int MAX_JSON_LENGTH = 4096;

    private final ObjectMapper objectMapper;

    public String parse(GeminiResponse response) {
        if (response == null
                || response.candidates() == null
                || response.candidates().isEmpty()) {
            throw invalidResponse();
        }

        if (response.promptFeedback() != null
                && response.promptFeedback().blockReason() != null
                && !response.promptFeedback().blockReason().isBlank()) {
            throw new IllegalStateException(
                    "Gemini가 추천 문구 생성 요청을 차단했습니다."
            );
        }

        GeminiResponse.Candidate candidate =
                response.candidates().getFirst();

        if (candidate == null
                || !"STOP".equals(candidate.finishReason())
                || candidate.content() == null
                || candidate.content().parts() == null) {
            throw invalidResponse();
        }

        // 생각 과정은 제외하고 실제 응답 텍스트만 연결
        String text = candidate.content().parts().stream()
                .filter(Objects::nonNull)
                .filter(part -> !Boolean.TRUE.equals(part.thought()))
                .map(GeminiResponse.Part::text)
                .filter(Objects::nonNull)
                .collect(Collectors.joining());

        if (text.isBlank() || text.length() > MAX_JSON_LENGTH) {
            throw invalidResponse();
        }

        JsonNode result;
        try {
            // JSON 뒤에 설명이나 다른 객체가 붙으면 정상 응답으로 처리하지 않음
            result = objectMapper.reader()
                    .with(DeserializationFeature.FAIL_ON_TRAILING_TOKENS)
                    .readTree(text);
        } catch (JacksonException exception) {
            throw new IllegalStateException(
                    "추천 문구 응답의 JSON 형식이 올바르지 않습니다."
            );
        }

        if (result == null || !result.isObject() || result.size() != 1) {
            throw invalidResponse();
        }

        JsonNode reasonNode = result.get("reason");
        if (reasonNode == null || !reasonNode.isTextual()) {
            throw invalidResponse();
        }

        String reason = reasonNode.asText().strip();

        if (reason.isBlank()
                || reason.codePointCount(0, reason.length()) > MAX_REASON_LENGTH
                || reason.codePoints().anyMatch(Character::isISOControl)) {
            throw new IllegalStateException(
                    "추천 문구는 줄바꿈 없이 200자 이내로 작성해야 합니다."
            );
        }

        return reason;
    }

    private IllegalStateException invalidResponse() {
        return new IllegalStateException(
                "추천 문구 생성 응답이 없거나 형식이 올바르지 않습니다."
        );
    }
}