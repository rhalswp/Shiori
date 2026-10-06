package com.shiori.ai.support;

import com.shiori.ai.dto.response.AiReviewGenerationResponse;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

class AiReviewResultValidatorTest {

    private final AiReviewResultValidator validator =
            new AiReviewResultValidator();

    private final Set<Long> allowedIds = Set.of(1L, 2L);

    @Test
    void acceptsValidSuccess() {
        assertDoesNotThrow(() -> validator.validate(
                success("가".repeat(500), (short) 8,
                        List.of(1L), validScores()),
                allowedIds
        ));
    }

    @Test
    void acceptsValidFailure() {
        AiReviewGenerationResponse result = new AiReviewGenerationResponse(
                AiReviewGenerationResponse.Status.FAILED,
                null,
                null,
                null,
                List.of(),
                List.of()
        );

        assertDoesNotThrow(
                () -> validator.validate(result, allowedIds)
        );
    }

    @Test
    void rejectsFailureContainingReviewData() {
        AiReviewGenerationResponse result = new AiReviewGenerationResponse(
                AiReviewGenerationResponse.Status.FAILED,
                "남아 있는 제목",
                null,
                null,
                List.of(),
                List.of()
        );

        assertThrows(IllegalStateException.class,
                () -> validator.validate(result, allowedIds));
    }

    @Test
    void rejectsInvalidContentLength() {
        for (int length : new int[]{499, 801}) {
            assertThrows(IllegalStateException.class,
                    () -> validator.validate(
                            success("가".repeat(length), (short) 8,
                                    List.of(1L), validScores()),
                            allowedIds
                    ));
        }
    }

    @Test
    void rejectsOutOfRangeRating() {
        for (short rating : new short[]{0, 11}) {
            assertThrows(IllegalStateException.class,
                    () -> validator.validate(
                            success("가".repeat(500), rating,
                                    List.of(1L), validScores()),
                            allowedIds
                    ));
        }
    }

    @Test
    void rejectsUnknownOrDuplicateSelectedEmotions() {
        for (List<Long> ids : List.of(
                List.of(3L),
                List.of(1L, 1L)
        )) {
            assertThrows(IllegalStateException.class,
                    () -> validator.validate(
                            success("가".repeat(500), (short) 8,
                                    ids, validScores()),
                            allowedIds
                    ));
        }
    }

    @Test
    void rejectsMissingEmotionScore() {
        assertThrows(IllegalStateException.class,
                () -> validator.validate(
                        success("가".repeat(500), (short) 8,
                                List.of(1L),
                                List.of(score(1L, "0.700"))),
                        allowedIds
                ));
    }

    @Test
    void rejectsDuplicateOrUnknownScoreIds() {
        for (long id : new long[]{1L, 3L}) {
            assertThrows(IllegalStateException.class,
                    () -> validator.validate(
                            success("가".repeat(500), (short) 8,
                                    List.of(1L),
                                    List.of(
                                            score(1L, "0.700"),
                                            score(id, "0.300")
                                    )),
                            allowedIds
                    ));
        }
    }

    @Test
    void rejectsInvalidScoreValues() {
        for (String value : List.of("-0.001", "1.001", "0.1234")) {
            assertThrows(IllegalStateException.class,
                    () -> validator.validate(
                            success("가".repeat(500), (short) 8,
                                    List.of(1L),
                                    List.of(
                                            score(1L, value),
                                            score(2L, "0.300")
                                    )),
                            allowedIds
                    ));
        }
    }

    private AiReviewGenerationResponse success(
            String content,
            Short rating,
            List<Long> emotionIds,
            List<AiReviewGenerationResponse.EmotionScore> scores
    ) {
        return new AiReviewGenerationResponse(
                AiReviewGenerationResponse.Status.SUCCESS,
                "작품의 주제와 특징",
                content,
                rating,
                emotionIds,
                scores
        );
    }

    private List<AiReviewGenerationResponse.EmotionScore> validScores() {
        return List.of(
                score(1L, "0.700"),
                score(2L, "0.300")
        );
    }

    private AiReviewGenerationResponse.EmotionScore score(
            Long id,
            String value
    ) {
        return new AiReviewGenerationResponse.EmotionScore(
                id,
                new BigDecimal(value)
        );
    }
}
