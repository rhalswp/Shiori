package com.shiori.ai.support;

import com.shiori.user.dto.response.UserReportResponse;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

import static com.shiori.user.support.UserReportFixtures.*;
import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;

class AiUserReportPromptBuilderTest {

    private final AiUserReportPromptBuilder builder = new AiUserReportPromptBuilder(JsonMapper.builder().build());

    @Test
    void includesStatisticsAndDoesNotSendExistingComment() {
        String prompt = builder.build(report().withComment("기존 AI 문구"));
        assertThat(prompt).contains("readingPattern", "favoriteGenres", "reviewSample", "이번 달",
                "공개 리뷰", "해시태그", "진단을 하지 않는다");
        assertThat(prompt).doesNotContain("기존 AI 문구", "@example.test", "userId");
    }

    @Test
    void rejectsInsufficientReviewSample() {
        var original = report();
        var insufficient = new UserReportResponse(4, original.readingPattern(), original.emotionVolume(),
                original.favoriteGenres(), original.recentKeywords(), original.recentKeywordFrom(),
                null, NOW, NOW.plusHours(24));
        assertThrows(IllegalArgumentException.class, () -> builder.build(insufficient));
    }
}
