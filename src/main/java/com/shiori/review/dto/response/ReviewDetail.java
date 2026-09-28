package com.shiori.review.dto.response;

import com.shiori.review.entity.ReviewStatus;

import java.time.OffsetDateTime;
import java.util.List;

public record ReviewDetail(
        Long id,
        String title,
        String content,
        Short rating,
        ReviewStatus status,
        BookInfo book,
        AuthorInfo author,
        List<ImageInfo> images,
        List<EmotionInfo> emotions,
        List<TagInfo> hashtags,
        int likeCount,
        int commentCount,
        int bookmarkCount,
        boolean isLiked,
        boolean isBookmarked,
        boolean isMine,
        OffsetDateTime publishedAt,
        OffsetDateTime updatedAt
) {

    public record BookInfo(
            Long id,
            String title,
            String author,
            String thumbnailUrl
    ) {
    }

    public record AuthorInfo(
            Long id,
            String nickname,
            String profileImageUrl
    ) {
    }

    public record ImageInfo(
            Long id,
            String imageUrl,
            boolean isThumbnail,
            int displayOrder
    ) {
    }

    public record EmotionInfo(
            Long id,
            String name
    ) {
    }

    public record TagInfo(
            Long id,
            String name
    ) {
    }
}