package com.shiori.ai.service;

import com.shiori.ai.client.GeminiClient;
import com.shiori.ai.dto.response.GeminiResponse;
import com.shiori.ai.support.AiBookReportPromptBuilder;
import com.shiori.ai.support.AiReportSummaryParser;
import com.shiori.book.dto.response.BookReportResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import tools.jackson.databind.json.JsonMapper;

import java.util.List;

import static com.shiori.book.support.BookReportFixtures.*;
import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;

class AiBookReportSummaryServiceTest {

    private final GeminiClient client = mock(GeminiClient.class);
    private final AiBookReportPromptBuilder builder = mock(AiBookReportPromptBuilder.class);
    private final BookReportResponse report = reactionReport();
    private AiBookReportSummaryService service;

    @BeforeEach
    void setUp() {
        service = new AiBookReportSummaryService(client, builder,
                new AiReportSummaryParser(JsonMapper.builder().build()));
        when(builder.build(report)).thenReturn("prompt");
    }

    @Test
    void parsesOnlyVisibleTextAndStripsOuterWhitespace() {
        when(client.generate("prompt")).thenReturn(new GeminiResponse(
                List.of(new GeminiResponse.Candidate(
                        new GeminiResponse.Content(List.of(
                                new GeminiResponse.Part("생각 과정", true),
                                new GeminiResponse.Part("{\"summary\":\" 등록된 평점은 8점입니다. \"}", false)
                        )), "STOP")), null));
        assertThat(service.generate(report)).isEqualTo("등록된 평점은 8점입니다.");
        verify(client, times(1)).generate("prompt");
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "{}", "{\"summary\":null}", "{\"summary\":\" \"}",
            "{\"summary\":\"설명\",\"extra\":1}", "{\"summary\":\"설명\"} {}",
            "설명 {\"summary\":\"설명\"}", "not-json"
    })
    void rejectsMalformedOrUnexpectedJson(String json) {
        when(client.generate("prompt")).thenReturn(response(json, "STOP"));
        assertThrows(RuntimeException.class, () -> service.generate(report));
    }

    @Test
    void rejectsTruncatedAndOversizedSummary() {
        when(client.generate("prompt")).thenReturn(response("{\"summary\":\"요약\"}", "MAX_TOKENS"));
        assertThrows(IllegalStateException.class, () -> service.generate(report));
        when(client.generate("prompt")).thenReturn(
                response("{\"summary\":\"" + "가".repeat(1001) + "\"}", "STOP"));
        assertThrows(IllegalStateException.class, () -> service.generate(report));
    }

    private GeminiResponse response(String json, String finish) {
        return new GeminiResponse(List.of(new GeminiResponse.Candidate(
                new GeminiResponse.Content(List.of(new GeminiResponse.Part(json, false))), finish)), null);
    }
}
