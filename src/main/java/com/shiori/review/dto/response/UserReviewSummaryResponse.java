package com.shiori.review.dto.response;

import java.time.OffsetDateTime;
import java.util.List;

public record UserReviewSummaryResponse(
        Long id,
        String title,
        String thumbnailUrl,
        String summary,
        Short rating,
        BookInfo book,
        AuthorInfo author,
        List<EmotionInfo> emotions,
        List<HashtagInfo> hashtags,
        int likeCount,
        int commentCount,
        int bookmarkCount,
        boolean isLiked,
        boolean isBookmarked,
        OffsetDateTime publishedAt
) {

    public record BookInfo(
            Long id,
            String title,
            String author
    ) {
    }

    public record AuthorInfo(
            Long id,
            String nickname,
            String profileImageUrl
    ) {
    }

    public record EmotionInfo(
            Long id,
            String name
    ) {
    }

    public record HashtagInfo(
            Long id,
            String name
    ) {
    }
}