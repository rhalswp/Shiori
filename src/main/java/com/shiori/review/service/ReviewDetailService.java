package com.shiori.review.service;

import com.shiori.book.entity.Book;
import com.shiori.global.exception.BusinessException;
import com.shiori.global.exception.ErrorCode;
import com.shiori.review.dto.response.ReviewDetail;
import com.shiori.review.entity.Review;
import com.shiori.review.entity.ReviewStatus;
import com.shiori.review.repository.ReviewBookmarkRepository;
import com.shiori.review.repository.ReviewImageRepository;
import com.shiori.review.repository.ReviewLikeRepository;
import com.shiori.review.repository.ReviewRepository;
import com.shiori.user.entity.User;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.List;
import java.util.Objects;

@Service
@RequiredArgsConstructor
public class ReviewDetailService {

    private final ReviewRepository reviewRepository;
    private final ReviewImageRepository imageRepository;
    private final ReviewLikeRepository likeRepository;
    private final ReviewBookmarkRepository bookmarkRepository;

    @Transactional(readOnly = true)
    public ReviewDetail getDetail(
            Long reviewId,
            Long viewerId
    ) {
        Review review = reviewRepository.findById(reviewId)
                .orElseThrow(
                        () -> new BusinessException(
                                ErrorCode.REVIEW_NOT_FOUND
                        )
                );

        if (review.getDeletedAt() != null) {
            throw new BusinessException(
                    ErrorCode.RESOURCE_DELETED
            );
        }

        User author = review.getUser();

        boolean mine = viewerId != null
                && Objects.equals(
                author.getId(),
                viewerId
        )
                && author.getDeletedAt() == null;

        validateDraftAccess(
                review,
                author,
                viewerId,
                mine
        );

        Book book = review.getBook();

        ReviewDetail.BookInfo bookInfo =
                book == null
                        ? null
                        : new ReviewDetail.BookInfo(
                        book.getId(),
                        book.getTitle(),
                        book.getAuthor(),
                        book.getThumbnailUrl()
                );

        boolean authorDeleted =
                author.getDeletedAt() != null;

        ReviewDetail.AuthorInfo authorInfo =
                new ReviewDetail.AuthorInfo(
                        author.getId(),
                        authorDeleted
                                ? "탈퇴한 사용자"
                                : author.getNickname(),
                        authorDeleted
                                ? null
                                : author.getProfileImageUrl()
                );

        List<ReviewDetail.ImageInfo> images =
                imageRepository
                        .findByReview_IdOrderByDisplayOrderAscIdAsc(
                                reviewId
                        )
                        .stream()
                        .map(image ->
                                new ReviewDetail.ImageInfo(
                                        image.getId(),
                                        image.getImageUrl(),
                                        image.isThumbnail(),
                                        image.getDisplayOrder()
                                )
                        )
                        .toList();

        List<ReviewDetail.EmotionInfo> emotions =
                review.getEmotions()
                        .stream()
                        .map(emotion ->
                                new ReviewDetail.EmotionInfo(
                                        emotion.getId(),
                                        emotion.getName()
                                )
                        )
                        .sorted(
                                Comparator.comparing(
                                        ReviewDetail.EmotionInfo::id
                                )
                        )
                        .toList();

        List<ReviewDetail.TagInfo> hashtags =
                review.getHashtags()
                        .stream()
                        .map(tag ->
                                new ReviewDetail.TagInfo(
                                        tag.getId(),
                                        tag.getName()
                                )
                        )
                        .sorted(
                                Comparator.comparing(
                                        ReviewDetail.TagInfo::id
                                )
                        )
                        .toList();

        boolean published =
                review.getStatus() == ReviewStatus.PUBLISHED;

        boolean liked = viewerId != null
                && published
                && likeRepository.existsByUserIdAndReviewId(
                viewerId,
                reviewId
        );

        boolean bookmarked = viewerId != null
                && published
                && bookmarkRepository.existsByUserIdAndReviewId(
                viewerId,
                reviewId
        );

        return new ReviewDetail(
                review.getId(),
                review.getTitle(),
                review.getContent(),
                review.getRating(),
                review.getStatus(),
                bookInfo,
                authorInfo,
                images,
                emotions,
                hashtags,
                review.getLikeCount(),
                review.getCommentCount(),
                review.getBookmarkCount(),
                liked,
                bookmarked,
                mine,
                review.getPublishedAt(),
                review.getUpdatedAt()
        );
    }

    private void validateDraftAccess(
            Review review,
            User author,
            Long viewerId,
            boolean mine
    ) {
        if (review.getStatus() != ReviewStatus.DRAFT) {
            return;
        }

        if (author.getDeletedAt() != null
                && Objects.equals(
                author.getId(),
                viewerId
        )) {
            throw new BusinessException(
                    ErrorCode.UNAUTHORIZED
            );
        }

        if (!mine) {
            throw new BusinessException(
                    viewerId == null
                            ? ErrorCode.UNAUTHORIZED
                            : ErrorCode.FORBIDDEN
            );
        }
    }
}