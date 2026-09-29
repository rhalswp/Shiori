package com.shiori.review.service;

import com.shiori.book.entity.Book;
import com.shiori.book.repository.BookStatsRepository;
import com.shiori.book.service.BookEmotionStatsService;
import com.shiori.search.event.ReviewSearchIndexChangedEvent;
import com.shiori.search.service.SearchIndexTaskEnqueueService;
import com.shiori.global.exception.BusinessException;
import com.shiori.global.exception.ErrorCode;
import com.shiori.review.entity.Review;
import com.shiori.review.entity.ReviewStatus;
import com.shiori.review.repository.HashtagStatsRepository;
import com.shiori.review.repository.ReviewRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.context.ApplicationEventPublisher;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class ReviewDeleteService {

    private final ApplicationEventPublisher eventPublisher;
    private final ReviewRepository reviewRepository;
    private final BookStatsRepository bookStatsRepository;
    private final HashtagStatsRepository hashtagStatsRepository;
    private final BookEmotionStatsService emotionStatsService;
    private final SearchIndexTaskEnqueueService searchIndexTaskEnqueueService;

    public ReviewDeleteService(
            ReviewRepository reviewRepository,
            BookStatsRepository bookStatsRepository,
            HashtagStatsRepository hashtagStatsRepository,
            BookEmotionStatsService emotionStatsService,
            ApplicationEventPublisher eventPublisher,
            SearchIndexTaskEnqueueService searchIndexTaskEnqueueService
    ) {
        this.reviewRepository = reviewRepository;
        this.bookStatsRepository = bookStatsRepository;
        this.hashtagStatsRepository = hashtagStatsRepository;
        this.emotionStatsService = emotionStatsService;
        this.eventPublisher = eventPublisher;
        this.searchIndexTaskEnqueueService = searchIndexTaskEnqueueService;
    }

    /** 작성자 본인의 리뷰를 삭제한다. */
    @Transactional
    public void delete(
            Long userId,
            Long reviewId
    ) {
        Review review = findReview(reviewId);

        validateOwner(
                userId,
                review
        );

        ReviewStatus status = review.getStatus();

        review.delete(
                OffsetDateTime.now(ZoneOffset.UTC)
        );

        if (status == ReviewStatus.DRAFT) {
            return;
        }

        Set<Long> hashtagIds = review.getHashtags()
                .stream()
                .map(hashtag -> hashtag.getId())
                .collect(Collectors.toSet());

        deletePublished(review);

        searchIndexTaskEnqueueService.enqueueReviewChange(
                reviewId,
                review.getBook().getId(),
                userId
        );

        searchIndexTaskEnqueueService.enqueueHashtagChanges(
                hashtagIds
        );

        eventPublisher.publishEvent(
                new ReviewSearchIndexChangedEvent(
                        reviewId,
                        review.getBook().getId(),
                        userId,
                        hashtagIds
                )
        );
    }

    private Review findReview(Long reviewId) {
        Review review = reviewRepository
                .findByIdForUpdate(reviewId)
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

        return review;
    }

    private void validateOwner(
            Long userId,
            Review review
    ) {
        if (!userId.equals(
                review.getUser().getId()
        )) {
            throw new BusinessException(
                    ErrorCode.FORBIDDEN
            );
        }
    }

    private void deletePublished(Review review) {
        Book book = review.getBook();
        Short rating = review.getRating();

        if (book == null || rating == null) {
            throw new BusinessException(
                    ErrorCode.INTERNAL_ERROR
            );
        }

        int updatedBooks =
                bookStatsRepository
                        .decrementPublishedReviewStats(
                                book.getId(),
                                rating
                        );

        if (updatedBooks != 1) {
            throw new BusinessException(
                    ErrorCode.INTERNAL_ERROR
            );
        }

        decrementHashtags(review);

        emotionStatsService.refresh(book);
    }

    private void decrementHashtags(Review review) {
        Set<Long> hashtagIds = review.getHashtags()
                .stream()
                .map(hashtag -> hashtag.getId())
                .collect(Collectors.toSet());

        if (hashtagIds.isEmpty()) {
            return;
        }

        int updatedHashtags =
                hashtagStatsRepository
                        .decrementUsageCounts(
                                hashtagIds
                        );

        if (updatedHashtags != hashtagIds.size()) {
            throw new BusinessException(
                    ErrorCode.INTERNAL_ERROR
            );
        }
    }
}