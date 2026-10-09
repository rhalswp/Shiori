package com.shiori.ai.support;

import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

import static com.shiori.book.support.BookReportFixtures.*;
import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;

class AiBookReportPromptBuilderTest {

    private final AiBookReportPromptBuilder builder =
            new AiBookReportPromptBuilder(JsonMapper.builder().build());

    @Test
    void includesStatisticsAndDistinguishesAiSamplesFromActualReaders() {
        String prompt = builder.build(reactionReport());
        assertThat(prompt).contains("\"ratingCount\":1", "\"aiReviewCount\":0",
                "실제 독자가 느꼈다고 말하지 않는다", "ageGenderGroups", "최근 인기");
    }

    @Test
    void refusesToGenerateForCollectingPage() {
        assertThrows(IllegalArgumentException.class, () -> builder.build(emptyReport()));
    }
}
