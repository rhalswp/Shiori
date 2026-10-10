package com.shiori.ai.support;

import com.shiori.ai.dto.response.GeminiResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import tools.jackson.databind.DeserializationFeature;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.util.Objects;
import java.util.stream.Collectors;

@Component
@RequiredArgsConstructor
public class AiReportSummaryParser {

    private final ObjectMapper objectMapper;

    public String parse(GeminiResponse response) {
        if (response == null || response.candidates() == null || response.candidates().isEmpty()
                || (response.promptFeedback() != null && response.promptFeedback().blockReason() != null
                && !response.promptFeedback().blockReason().isBlank())) {
            throw invalidResponse();
        }
        var candidate = response.candidates().getFirst();
        if (candidate == null || !"STOP".equals(candidate.finishReason())
                || candidate.content() == null || candidate.content().parts() == null) {
            throw invalidResponse();
        }
        String json = candidate.content().parts().stream().filter(Objects::nonNull)
                .filter(part -> !Boolean.TRUE.equals(part.thought()))
                .map(GeminiResponse.Part::text).filter(Objects::nonNull).collect(Collectors.joining());
        if (json.isBlank() || json.length() > 8192) {
            throw invalidResponse();
        }
        JsonNode node = objectMapper.reader().with(DeserializationFeature.FAIL_ON_TRAILING_TOKENS)
                .readTree(json);
        if (node == null || !node.isObject() || node.size() != 1 || node.get("summary") == null
                || !node.get("summary").isTextual()) {
            throw invalidResponse();
        }
        String summary = node.get("summary").asText().strip();
        if (summary.isBlank() || summary.codePointCount(0, summary.length()) > 1000
                || summary.codePoints().anyMatch(value ->
                Character.isISOControl(value) && value != '\n' && value != '\r')) {
            throw invalidResponse();
        }
        return summary;
    }

    private IllegalStateException invalidResponse() {
        return new IllegalStateException("리포트 해석 응답 형식이 올바르지 않습니다.");
    }
}
