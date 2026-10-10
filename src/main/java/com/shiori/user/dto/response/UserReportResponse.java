package com.shiori.user.dto.response;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;

@com.fasterxml.jackson.annotation.JsonIgnoreProperties(ignoreUnknown = true)
public record UserReportResponse(
        long reviewSample,
        ReadingPattern readingPattern,
        List<CountItem> emotionVolume,
        List<GenreItem> favoriteGenres,
        List<CountItem> recentKeywords,
        OffsetDateTime recentKeywordFrom,
        String aiComment,
        OffsetDateTime generatedAt,
        OffsetDateTime expiresAt
) {
    public UserReportResponse {
        emotionVolume = List.copyOf(emotionVolume);
        favoriteGenres = List.copyOf(favoriteGenres);
        recentKeywords = List.copyOf(recentKeywords);
    }

    public List<String> pages() {
        List<String> pages = new ArrayList<>();
        if (aiComment != null && !aiComment.isBlank()) {
            pages.add("AI_SUMMARY");
        }
        pages.add("READING_PATTERN");
        if (!emotionVolume.isEmpty()) {
            pages.add("EMOTION_VOLUME");
        }
        if (!favoriteGenres.isEmpty()) {
            pages.add("FAVORITE_GENRES");
        }
        if (!recentKeywords.isEmpty()) {
            pages.add("RECENT_KEYWORDS");
        }
        return List.copyOf(pages);
    }

    @com.fasterxml.jackson.annotation.JsonProperty("pages")
    public List<String> getPages() {
        return pages();
    }

    public UserReportResponse withComment(String comment) {
        return new UserReportResponse(reviewSample, readingPattern, emotionVolume,
                favoriteGenres, recentKeywords, recentKeywordFrom, comment, generatedAt, expiresAt);
    }

    public record ReadingPattern(List<MonthlyCount> monthly) {
        public ReadingPattern {
            monthly = List.copyOf(monthly);
        }
    }

    public record MonthlyCount(String month, long count) {
    }

    public record CountItem(Long id, String name, long count) {
    }

    public record GenreItem(Long id, String name, long count, BigDecimal ratio) {
    }
}
