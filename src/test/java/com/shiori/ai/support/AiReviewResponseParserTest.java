package com.shiori.ai.support;

import com.shiori.ai.dto.response.AiReviewGenerationResponse;
import com.shiori.ai.dto.response.GeminiResponse;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;

class AiReviewResponseParserTest {

    private final AiReviewResponseParser parser =
            new AiReviewResponseParser(
                    JsonMapper.builder().build()
            );

    @Test
    void parsesSuccessResult() {
        AiReviewGenerationResponse result = parser.parse(response("""
                {
                  "status": "SUCCESS",
                  "title": "작품의 주제",
                  "content": "리뷰 본문",
                  "rating": 8,
                  "emotionIds": [1],
                  "emotionScores": [
                    {"emotionId": 1, "score": 0.700}
                  ]
                }
                """));

        assertThat(result.status())
                .isEqualTo(AiReviewGenerationResponse.Status.SUCCESS);
        assertThat(result.title()).isEqualTo("작품의 주제");
        assertThat(result.rating()).isEqualTo((short) 8);
        assertThat(result.emotionIds()).containsExactly(1L);
    }

    @Test
    void returnsFailedResultWithoutThrowing() {
        AiReviewGenerationResponse result = parser.parse(response("""
                {
                  "status": "FAILED",
                  "title": null,
                  "content": null,
                  "rating": null,
                  "emotionIds": [],
                  "emotionScores": []
                }
                """));

        assertThat(result.status())
                .isEqualTo(AiReviewGenerationResponse.Status.FAILED);
        assertThat(result.content()).isNull();
    }

    @Test
    void excludesThoughtParts() {
        GeminiResponse response = new GeminiResponse(
                List.of(new GeminiResponse.Candidate(
                        new GeminiResponse.Content(List.of(
                                new GeminiResponse.Part(
                                        "생각 과정",
                                        true
                                ),
                                new GeminiResponse.Part(
                                        """
                                        {
                                          "status": "FAILED",
                                          "title": null,
                                          "content": null,
                                          "rating": null,
                                          "emotionIds": [],
                                          "emotionScores": []
                                        }
                                        """,
                                        false
                                )
                        )),
                        "STOP"
                )),
                null
        );

        assertThat(parser.parse(response).status())
                .isEqualTo(AiReviewGenerationResponse.Status.FAILED);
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
    void rejectsIncompleteGeneration() {
        GeminiResponse response = new GeminiResponse(
                List.of(new GeminiResponse.Candidate(
                        new GeminiResponse.Content(List.of(
                                new GeminiResponse.Part("{}", false)
                        )),
                        "MAX_TOKENS"
                )),
                null
        );

        assertThrows(IllegalStateException.class,
                () -> parser.parse(response));
    }

    @Test
    void rejectsMissingResponseOrCandidates() {
        assertThrows(IllegalStateException.class,
                () -> parser.parse(null));

        assertThrows(IllegalStateException.class,
                () -> parser.parse(
                        new GeminiResponse(List.of(), null)
                ));
    }

    @Test
    void rejectsInvalidJson() {
        assertThrows(IllegalStateException.class,
                () -> parser.parse(response("JSON이 아닌 응답")));
    }

    @Test
    void rejectsMissingStatus() {
        assertThrows(IllegalStateException.class,
                () -> parser.parse(response("{}")));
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
