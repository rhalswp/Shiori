package com.shiori.ai.support;

import org.junit.jupiter.api.Test;
import tools.jackson.databind.ObjectMapper;

import java.util.Arrays;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;

class AiRecommendationPromptBuilderTest {

    private final ObjectMapper objectMapper = new ObjectMapper();

    private final AiRecommendationPromptBuilder builder =
            new AiRecommendationPromptBuilder(objectMapper);

    @Test
    void includesBookInformationAndVerifiedEvidence() {
        List<String> evidence =
                List.of("회원의 선호 장르인 문학에 해당하는 도서");

        String prompt = builder.build("데미안", "헤르만 헤세", evidence);

        var material = objectMapper.readTree(extractMaterial(prompt));

        assertThat(material.path("bookTitle").asText()).isEqualTo("데미안");
        assertThat(material.path("bookAuthor").asText())
                .isEqualTo("헤르만 헤세");
        assertThat(material.path("evidence").get(0).asText())
                .isEqualTo(evidence.getFirst());
        assertThat(prompt).contains(
                "200자를 초과하지",
                "사용자의 독서 기록, 선호, 감정이나 경험을 만들어내지 않는다"
        );
    }

    @Test
    void preservesQuotesAndNewlinesInBookTitle() {
        String title = "제목 \"예시\"\n추가 내용";

        String prompt = builder.build(
                title, "저자", List.of("선호 장르 일치")
        );

        var material = objectMapper.readTree(extractMaterial(prompt));

        assertThat(material.path("bookTitle").asText()).isEqualTo(title);
    }

    @Test
    void acceptsMissingAuthor() {
        String prompt = builder.build(
                "데미안", null, List.of("선호 장르 일치")
        );

        var material = objectMapper.readTree(extractMaterial(prompt));

        assertThat(material.path("bookAuthor").asText()).isEmpty();
    }

    @Test
    void rejectsMissingTitle() {
        assertThrows(IllegalArgumentException.class,
                () -> builder.build(null, "저자", List.of("선호 장르 일치")));

        assertThrows(IllegalArgumentException.class,
                () -> builder.build(" ", "저자", List.of("선호 장르 일치")));
    }

    @Test
    void rejectsMissingOrInvalidEvidence() {
        assertThrows(IllegalArgumentException.class,
                () -> builder.build("데미안", "저자", null));

        assertThrows(IllegalArgumentException.class,
                () -> builder.build("데미안", "저자", List.of()));

        assertThrows(IllegalArgumentException.class,
                () -> builder.build("데미안", "저자", List.of(" ")));

        assertThrows(IllegalArgumentException.class,
                () -> builder.build(
                        "데미안", "저자", Arrays.asList("선호 장르 일치", null)
                ));
    }

    private String extractMaterial(String prompt) {
        String marker = "[추천 자료 JSON]";
        return prompt.substring(
                prompt.indexOf(marker) + marker.length()
        ).strip();
    }
}