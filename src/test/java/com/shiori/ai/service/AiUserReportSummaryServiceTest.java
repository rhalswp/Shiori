package com.shiori.ai.service;

import com.shiori.ai.client.GeminiClient;
import com.shiori.ai.dto.response.GeminiResponse;
import com.shiori.ai.support.AiUserReportPromptBuilder;
import com.shiori.ai.support.AiReportSummaryParser;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import tools.jackson.databind.json.JsonMapper;

import java.util.List;

import static com.shiori.user.support.UserReportFixtures.*;
import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;

class AiUserReportSummaryServiceTest {

    private final GeminiClient client = mock(GeminiClient.class);
    private final AiUserReportPromptBuilder builder = mock(AiUserReportPromptBuilder.class);
    private AiUserReportSummaryService service;

    @BeforeEach
    void setUp() {
        service = new AiUserReportSummaryService(client, builder,
                new AiReportSummaryParser(JsonMapper.builder().build()));
        when(builder.build(report())).thenReturn("prompt");
    }

    @Test
    void ignoresThoughtPartsAndParsesVisibleSummary() {
        when(client.generate("prompt")).thenReturn(new GeminiResponse(List.of(new GeminiResponse.Candidate(
                new GeminiResponse.Content(List.of(new GeminiResponse.Part("생각", true),
                        new GeminiResponse.Part("{\"summary\":\" 문학 리뷰가 많아요. \"}", false))), "STOP")), null));
        assertThat(service.generate(report())).isEqualTo("문학 리뷰가 많아요.");
    }

    @ParameterizedTest
    @ValueSource(strings = {"{}", "{\"summary\":null}", "{\"summary\":\" \"}",
            "{\"summary\":\"설명\",\"extra\":1}", "{\"summary\":\"설명\"} {}",
            "설명 {\"summary\":\"설명\"}", "not-json", "{\"summary\":123}"})
    void rejectsInvalidJson(String json) {
        when(client.generate("prompt")).thenReturn(response(json, "STOP"));
        assertThrows(RuntimeException.class, () -> service.generate(report()));
    }

    @Test
    void rejectsTruncatedOversizedAndBlockedOutput() {
        when(client.generate("prompt")).thenReturn(response("{\"summary\":\"요약\"}", "MAX_TOKENS"));
        assertThrows(IllegalStateException.class, () -> service.generate(report()));
        when(client.generate("prompt")).thenReturn(response("{\"summary\":\"" + "가".repeat(1001) + "\"}", "STOP"));
        assertThrows(IllegalStateException.class, () -> service.generate(report()));
        when(client.generate("prompt")).thenReturn(new GeminiResponse(List.of(),
                new GeminiResponse.PromptFeedback("SAFETY")));
        assertThrows(IllegalStateException.class, () -> service.generate(report()));
    }

    @Test
    void rejectsMissingResponse() {
        when(client.generate("prompt")).thenReturn(null);
        assertThrows(IllegalStateException.class, () -> service.generate(report()));
    }

    private GeminiResponse response(String json, String finish) {
        return new GeminiResponse(List.of(new GeminiResponse.Candidate(new GeminiResponse.Content(
                List.of(new GeminiResponse.Part(json, false))), finish)), null);
    }
}
