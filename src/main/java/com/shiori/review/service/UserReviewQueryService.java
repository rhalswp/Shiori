package com.shiori.review.service;

import com.shiori.book.entity.Book;
import com.shiori.global.exception.BusinessException;
import com.shiori.global.exception.ErrorCode;
import com.shiori.review.dto.response.UserReviewListResponse;
import com.shiori.review.dto.response.UserReviewSummaryResponse;
import com.shiori.review.entity.Review;
import com.shiori.review.entity.ReviewStatus;
import com.shiori.review.repository.ReviewBookmarkRepository;
import com.shiori.review.repository.ReviewLikeRepository;
import com.shiori.review.repository.ReviewRepository;
import com.shiori.user.entity.User;
import com.shiori.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.util.HtmlUtils;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class UserReviewQueryService {

    private static final int SUMMARY_LENGTH = 80;

    private final UserRepository userRepository;
    private final ReviewRepository reviewRepository;
    private final ReviewLikeRepository likeRepository;
    private final ReviewBookmarkRepository bookmarkRepository;

    @Transactional(readOnly = true)
    public UserReviewListResponse getReviews(
            Long userId,
            Long viewerId,
            int page,
            int size
    ) {
        validatePage(page, size);

        userRepository.findByIdAndDeletedAtIsNull(userId)
                .orElseThrow(
                        () -> new BusinessException(
                                ErrorCode.USER_NOT_FOUND
                        )
                );

        Page<Review> reviewPage =
                reviewRepository.findPublishedReviewsByUserId(
                        userId,
                        ReviewStatus.PUBLISHED,
                        PageRequest.of(page, size)
                );

        List<Long> reviewIds = reviewPage.getContent()
                .stream()
                .map(Review::getId)
                .toList();

        if (reviewIds.isEmpty()) {
            return emptyResponse(reviewPage);
        }

        Map<Long, Review> reviewsById =
                reviewRepository.findAllWithDetailsByIdIn(reviewIds)
                        .stream()
                        .collect(
                                Collectors.toMap(
                                        Review::getId,
                                        Function.identity()
                                )
                        );

        Set<Long> likedReviewIds =
                findLikedReviewIds(viewerId, reviewIds);

        Set<Long> bookmarkedReviewIds =
                findBookmarkedReviewIds(viewerId, reviewIds);

        List<UserReviewSummaryResponse> content =
                reviewIds.stream()
                        .map(reviewsById::get)
                        .map(review -> toResponse(
                                review,
                                likedReviewIds,
                                bookmarkedReviewIds
                        ))
                        .toList();

        return new UserReviewListResponse(
                content,
                reviewPage.getNumber(),
                reviewPage.getSize(),
                reviewPage.getTotalElements(),
                reviewPage.getTotalPages(),
                reviewPage.isFirst(),
                reviewPage.isLast()
        );
    }

    private Set<Long> findLikedReviewIds(
            Long viewerId,
            List<Long> reviewIds
    ) {
        if (viewerId == null) {
            return Set.of();
        }

        return Set.copyOf(
                likeRepository.findReviewIdsByUserIdAndReviewIdIn(
                        viewerId,
                        reviewIds
                )
        );
    }

    private Set<Long> findBookmarkedReviewIds(
            Long viewerId,
            List<Long> reviewIds
    ) {
        if (viewerId == null) {
            return Set.of();
        }

        return Set.copyOf(
                bookmarkRepository.findReviewIdsByUserIdAndReviewIdIn(
                        viewerId,
                        reviewIds
                )
        );
    }

    private UserReviewSummaryResponse toResponse(
            Review review,
            Set<Long> likedReviewIds,
            Set<Long> bookmarkedReviewIds
    ) {
        Book book = review.getBook();
        User author = review.getUser();

        List<UserReviewSummaryResponse.EmotionInfo> emotions =
                review.getEmotions()
                        .stream()
                        .map(emotion ->
                                new UserReviewSummaryResponse.EmotionInfo(
                                        emotion.getId(),
                                        emotion.getName()
                                )
                        )
                        .sorted(
                                Comparator.comparing(
                                        UserReviewSummaryResponse
                                                .EmotionInfo::id
                                )
                        )
                        .toList();

        List<UserReviewSummaryResponse.HashtagInfo> hashtags =
                review.getHashtags()
                        .stream()
                        .map(hashtag ->
                                new UserReviewSummaryResponse.HashtagInfo(
                                        hashtag.getId(),
                                        hashtag.getName()
                                )
                        )
                        .sorted(
                                Comparator.comparing(
                                        UserReviewSummaryResponse
                                                .HashtagInfo::id
                                )
                        )
                        .toList();

        String thumbnailUrl =
                review.getThumbnailUrl() != null
                        ? review.getThumbnailUrl()
                        : book.getThumbnailUrl();

        return new UserReviewSummaryResponse(
                review.getId(),
                review.getTitle(),
                thumbnailUrl,
                summarize(review.getContent()),
                review.getRating(),
                new UserReviewSummaryResponse.BookInfo(
                        book.getId(),
                        book.getTitle(),
                        book.getAuthor()
                ),
                new UserReviewSummaryResponse.AuthorInfo(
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

    private UserReviewListResponse emptyResponse(
            Page<Review> reviewPage
    ) {
        return new UserReviewListResponse(
                List.of(),
                reviewPage.getNumber(),
                reviewPage.getSize(),
                reviewPage.getTotalElements(),
                reviewPage.getTotalPages(),
                reviewPage.isFirst(),
                reviewPage.isLast()
        );
    }

    private void validatePage(int page, int size) {
        if (page < 0 || size < 1 || size > 100) {
            throw new BusinessException(
                    ErrorCode.INVALID_INPUT
            );
        }
    }
}