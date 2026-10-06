package com.shiori.ai.support;

import com.shiori.ai.dto.response.AiReviewGenerationResponse;
import com.shiori.ai.dto.response.GeminiResponse;
import com.shiori.ai.exception.AiReviewException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;

import java.util.stream.Collectors;

@Component
@RequiredArgsConstructor
public class AiReviewResponseParser {

    private final ObjectMapper objectMapper;

    public AiReviewGenerationResponse parse(GeminiResponse response) {
        if (response == null) {
            throw invalidResponse();
        }

        if (response.promptFeedback() != null
                && response.promptFeedback().blockReason() != null
                && !response.promptFeedback().blockReason().isBlank()) {
            throw new AiReviewException(
                    "Gemini가 리뷰 생성 요청을 차단했습니다."
            );
        }

        if (response.candidates() == null
                || response.candidates().isEmpty()) {
            throw invalidResponse();
        }

        GeminiResponse.Candidate candidate =
                response.candidates().getFirst();

        if (candidate == null) {
            throw invalidResponse();
        }

        if (!"STOP".equals(candidate.finishReason())) {
            String reason = switch (candidate.finishReason()) {
                case "MAX_TOKENS" -> "출력 토큰 한도 도달";
                case "SAFETY" -> "안전 정책에 의한 중단";
                case "RECITATION" -> "인용 제한에 의한 중단";
                case null -> "종료 사유 누락";
                default -> "기타 종료 사유";
            };
            throw new AiReviewException("AI 리뷰 생성 미완료: " + reason);
        }

        if (candidate.content() == null
                || candidate.content().parts() == null) {
            throw invalidResponse();
        }

        String text = candidate.content().parts()
                .stream()
                .filter(part -> part != null)
                .filter(part -> !Boolean.TRUE.equals(part.thought()))
                .map(GeminiResponse.Part::text)
                .filter(value -> value != null)
                .collect(Collectors.joining());

        if (text.isBlank()) {
            throw invalidResponse();
        }

        try {
            AiReviewGenerationResponse result = objectMapper.readValue(
                    text,
                    AiReviewGenerationResponse.class
            );

            if (result == null || result.status() == null) {
                throw invalidResponse();
            }

            return result;
        } catch (JacksonException exception) {
            throw new AiReviewException(
                    "AI 리뷰 응답의 JSON 형식이 올바르지 않습니다."
            );
        }
    }

    private AiReviewException invalidResponse() {
        return new AiReviewException(
                "AI 리뷰 생성 응답이 없거나 정상적으로 완료되지 않았습니다."
        );
    }
}
