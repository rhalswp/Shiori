package com.shiori.ai.support;

import com.shiori.ai.dto.response.GeminiResponse;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import tools.jackson.databind.json.JsonMapper;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class AiRecommendationResponseParserTest {

    private final AiRecommendationResponseParser parser =
            new AiRecommendationResponseParser(
                    JsonMapper.builder().build()
            );

    @Test
    void parsesReasonAndRemovesSurroundingWhitespace() {
        String reason = parser.parse(response(
                """
                {"reason":"  선호하시는 장르와 어울리는 도서예요.  "}
                """
        ));

        assertEquals("선호하시는 장르와 어울리는 도서예요.", reason);
    }

    @Test
    void acceptsTwoHundredCharacters() {
        String reason = "가".repeat(200);

        assertEquals(
                reason,
                parser.parse(response("{\"reason\":\"" + reason + "\"}"))
        );
    }

    @Test
    void rejectsMoreThanTwoHundredCharacters() {
        String json = "{\"reason\":\"" + "가".repeat(201) + "\"}";

        assertThrows(IllegalStateException.class,
                () -> parser.parse(response(json)));
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "",
            "{}",
            "[]",
            "null",
            "{\"reason\":null}",
            "{\"reason\":8}",
            "{\"reason\":\"\"}",
            "{\"reason\":\"   \"}",
            "{\"title\":\"추천\"}",
            "{\"reason\":\"추천\",\"extra\":true}",
            "{\"reason\":\"첫 줄\\n둘째 줄\"}",
            "{\"reason\":\"첫 줄\\t둘째 줄\"}",
            "{\"reason\":\"추천\"} {}",
            "{\"reason\":\"추천\"} 설명",
            "```json\n{\"reason\":\"추천\"}\n```"
    })
    void rejectsInvalidJsonOrReason(String json) {
        assertThrows(IllegalStateException.class,
                () -> parser.parse(response(json)));
    }

    @Test
    void excludesThoughtParts() {
        GeminiResponse response = new GeminiResponse(
                List.of(new GeminiResponse.Candidate(
                        new GeminiResponse.Content(List.of(
                                new GeminiResponse.Part("생각 과정", true),
                                new GeminiResponse.Part(
                                        "{\"reason\":\"추천 문구예요.\"}", false
                                )
                        )),
                        "STOP"
                )),
                null
        );

        assertEquals("추천 문구예요.", parser.parse(response));
    }

    @ParameterizedTest
    @ValueSource(strings = {"MAX_TOKENS", "SAFETY", "RECITATION"})
    void rejectsIncompleteGeneration(String finishReason) {
        GeminiResponse response = new GeminiResponse(
                List.of(new GeminiResponse.Candidate(
                        new GeminiResponse.Content(List.of(
                                new GeminiResponse.Part(
                                        "{\"reason\":\"추천 문구예요.\"}", false
                                )
                        )),
                        finishReason
                )),
                null
        );

        assertThrows(IllegalStateException.class,
                () -> parser.parse(response));
    }

    @Test
    void rejectsBlockedResponse() {
        GeminiResponse response = new GeminiResponse(
                List.of(),
                new GeminiResponse.PromptFeedback("SAFETY")
        );

        assertThrows(IllegalStateException.class,
                () -> parser.parse(response));
    }

    @Test
    void rejectsMissingResponse() {
        assertThrows(IllegalStateException.class,
                () -> parser.parse(null));

        assertThrows(IllegalStateException.class,
                () -> parser.parse(new GeminiResponse(null, null)));

        assertThrows(IllegalStateException.class,
                () -> parser.parse(new GeminiResponse(List.of(), null)));
    }

    private GeminiResponse response(String text) {
        return new GeminiResponse(
                List.of(new GeminiResponse.Candidate(
                        new GeminiResponse.Content(List.of(
                                new GeminiResponse.Part(text, false)
                        )),
                        "STOP"
                )),
                null
        );
    }
}