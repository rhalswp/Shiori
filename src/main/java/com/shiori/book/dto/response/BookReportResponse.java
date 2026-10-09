package com.shiori.book.dto.response;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public record BookReportResponse(
        Long bookId,
        String bookTitle,
        String bookAuthor,
        List<Page> pages,
        String aiSummary,
        ReaderAnalysis readerAnalysis,
        EmotionAnalysis emotionAnalysis,
        ReaderReaction readerReaction,
        Map<Page, String> insights,
        OffsetDateTime generatedAt,
        OffsetDateTime expiresAt
) {
    public BookReportResponse {
        pages = List.copyOf(pages);
        insights = Map.copyOf(insights);
    }

    public static BookReportResponse create(
            Long bookId, String title, String author,
            ReaderAnalysis readers, EmotionAnalysis emotions,
            ReaderReaction reactions, OffsetDateTime generatedAt
    ) {
        return new BookReportResponse(
                bookId, title, author, pagesFor(null, readers, emotions, reactions),
                null, readers, emotions, reactions, Map.of(), generatedAt, generatedAt.plusHours(24)
        );
    }

    public BookReportResponse withSummary(String summary) {
        if (!hasAnalysisData()) {
            return this;
        }
        return new BookReportResponse(
                bookId, bookTitle, bookAuthor,
                pagesFor(summary, readerAnalysis, emotionAnalysis, readerReaction),
                summary, readerAnalysis, emotionAnalysis, readerReaction, insights, generatedAt, expiresAt
        );
    }

    public BookReportResponse withInsights(Map<Page, String> chartInsights) {
        return new BookReportResponse(bookId, bookTitle, bookAuthor, pages, aiSummary,
                readerAnalysis, emotionAnalysis, readerReaction, chartInsights, generatedAt, expiresAt);
    }

    public boolean hasAnalysisData() {
        return !pages.contains(Page.DATA_COLLECTING);
    }

    private static List<Page> pagesFor(
            String summary, ReaderAnalysis readers,
            EmotionAnalysis emotions, ReaderReaction reactions
    ) {
        List<Page> result = new ArrayList<>();
        if (!readers.ageGroups().isEmpty()) {
            result.add(Page.READER_ANALYSIS);
        }
        if (!emotions.emotions().isEmpty()) {
            result.add(Page.EMOTION_ANALYSIS);
        }
        if (reactions.hasData()) {
            result.add(Page.READER_REACTION);
        }
        if (result.isEmpty()) {
            return List.of(Page.DATA_COLLECTING);
        }
        if (summary != null && !summary.isBlank()) {
            result.addFirst(Page.AI_SUMMARY);
        }
        return List.copyOf(result);
    }

    public enum Page {
        AI_SUMMARY, READER_ANALYSIS, EMOTION_ANALYSIS, READER_REACTION, DATA_COLLECTING
    }

    public record ReaderAnalysis(
            long sampleSize, List<Distribution> ageGroups, List<Distribution> genders,
            List<AgeGenderGroup> ageGenderGroups, List<AgeGenderGroup> primaryGroups
    ) {
        public ReaderAnalysis {
            ageGroups = List.copyOf(ageGroups);
            genders = List.copyOf(genders);
            ageGenderGroups = List.copyOf(ageGenderGroups);
            primaryGroups = List.copyOf(primaryGroups);
        }
    }

    public record Distribution(String label, long count, BigDecimal ratio) {
    }

    public record AgeGenderGroup(
            String ageGroup, String gender, long count, BigDecimal ratio
    ) {
    }

    public record EmotionAnalysis(
            int reviewSample, boolean includesAiScore,
            List<EmotionScore> emotions, List<EmotionScore> topEmotions
    ) {
        public EmotionAnalysis {
            emotions = List.copyOf(emotions);
            topEmotions = List.copyOf(topEmotions);
        }
    }

    public record EmotionScore(Long id, String name, BigDecimal score) {
    }

    public record ReaderReaction(
            BigDecimal averageRating, long ratingCount, long reviewCount,
            long aiReviewCount, long likeCount, long wishCount,
            List<RatingBucket> ratingDistribution, List<TagCount> topHashtags
    ) {
        public ReaderReaction {
            ratingDistribution = List.copyOf(ratingDistribution);
            topHashtags = List.copyOf(topHashtags);
        }

        public boolean hasData() {
            return reviewCount > 0 || ratingCount > 0 || likeCount > 0
                    || wishCount > 0 || !topHashtags.isEmpty();
        }
    }

    public record RatingBucket(int score, long count) {
    }

    public record TagCount(Long id, String name, long count) {
    }
}
