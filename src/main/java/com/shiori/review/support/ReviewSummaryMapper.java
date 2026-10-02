package com.shiori.review.support;

import com.shiori.book.entity.Book;
import com.shiori.review.dto.response.UserReviewSummaryResponse;
import com.shiori.review.dto.response.UserReviewSummaryResponse.AuthorInfo;
import com.shiori.review.dto.response.UserReviewSummaryResponse.BookInfo;
import com.shiori.review.dto.response.UserReviewSummaryResponse.EmotionInfo;
import com.shiori.review.dto.response.UserReviewSummaryResponse.HashtagInfo;
import com.shiori.review.entity.Review;
import com.shiori.user.entity.User;
import org.springframework.stereotype.Component;
import org.springframework.web.util.HtmlUtils;

import java.util.Comparator;
import java.util.List;
import java.util.Set;

@Component
public class ReviewSummaryMapper {

    private static final int SUMMARY_LENGTH = 80;

    public UserReviewSummaryResponse toResponse(
            Review review,
            Set<Long> likedReviewIds,
            Set<Long> bookmarkedReviewIds
    ) {
        Book book = review.getBook();
        User author = review.getUser();

        List<EmotionInfo> emotions = review.getEmotions()
                .stream()
                .map(emotion -> new EmotionInfo(
                        emotion.getId(),
                        emotion.getName()
                ))
                .sorted(Comparator.comparing(EmotionInfo::id))
                .toList();

        List<HashtagInfo> hashtags = review.getHashtags()
                .stream()
                .map(hashtag -> new HashtagInfo(
                        hashtag.getId(),
                        hashtag.getName()
                ))
                .sorted(Comparator.comparing(HashtagInfo::id))
                .toList();

        String thumbnailUrl = review.getThumbnailUrl() != null
                ? review.getThumbnailUrl()
                : book.getThumbnailUrl();

        return new UserReviewSummaryResponse(
                review.getId(),
                review.getTitle(),
                thumbnailUrl,
                summarize(review.getContent()),
                review.getRating(),
                new BookInfo(
                        book.getId(),
                        book.getTitle(),
                        book.getAuthor()
                ),
                new AuthorInfo(
                        author.getId(),
                        author.getNickname(),
                        author.getProfileImageUrl()
                ),
                emotions,
                hashtags,
                review.getLikeCount(),
                review.getCommentCount(),
                review.getBookmarkCount(),
                likedReviewIds.contains(review.getId()),
                bookmarkedReviewIds.contains(review.getId()),
                review.getPublishedAt()
        );
    }

    private String summarize(String content) {
        if (content == null || content.isBlank()) {
            return "";
        }

        String text = HtmlUtils.htmlUnescape(
                        content.replaceAll("<[^>]+>", " ")
                )
                .replaceAll("\\s+", " ")
                .trim();

        if (text.length() <= SUMMARY_LENGTH) {
            return text;
        }

        return text.substring(0, SUMMARY_LENGTH) + "...";
    }
}