package com.shiori.review.service;

import com.shiori.global.exception.BusinessException;
import com.shiori.global.exception.ErrorCode;
import com.shiori.review.dto.request.ReviewWriteRequest;
import com.shiori.review.dto.response.ReviewCreateResponse;
import com.shiori.review.entity.Hashtag;
import com.shiori.review.entity.Review;
import com.shiori.review.entity.ReviewStatus;
import com.shiori.review.repository.ReviewRepository;
import com.shiori.search.event.ReviewSearchIndexChangedEvent;
import com.shiori.search.service.SearchIndexTaskEnqueueService;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class ReviewUpdateService {

    private final ReviewRepository reviewRepository;
    private final EmotionService emotionService;
    private final HashtagService hashtagService;
    private final ReviewImageReplaceService imageReplaceService;
    private final ReviewUpdateEffectsService effectsService;
    private final SearchIndexTaskEnqueueService indexTaskService;
    private final ApplicationEventPublisher eventPublisher;

    public ReviewUpdateService(
            ReviewRepository reviewRepository,
            EmotionService emotionService,
            HashtagService hashtagService,
            ReviewImageReplaceService imageReplaceService,
            ReviewUpdateEffectsService effectsService,
            SearchIndexTaskEnqueueService indexTaskService,
            ApplicationEventPublisher eventPublisher
    ) {
        this.reviewRepository = reviewRepository;
        this.emotionService = emotionService;
        this.hashtagService = hashtagService;
        this.imageReplaceService = imageReplaceService;
        this.effectsService = effectsService;
        this.indexTaskService = indexTaskService;
        this.eventPublisher = eventPublisher;
    }

    /** 작성자의 발행 리뷰 내용을 수정한다. */
    @Transactional
    public ReviewCreateResponse updatePublished(
            Long userId,
            Long reviewId,
            ReviewWriteRequest request
    ) {
        validatePublishedRequest(request);

        Review review = findReviewForUpdate(
                userId,
                reviewId
        );

        validatePublishedReview(review);
        validateBook(review, request.bookId());

        short previousRating = review.getRating();

        Set<Hashtag> previousHashtags =
                Set.copyOf(review.getHashtags());

        Set<Long> previousEmotionIds =
                review.getEmotions()
                        .stream()
                        .map(emotion -> emotion.getId())
                        .collect(Collectors.toSet());

        var updatedEmotions =
                emotionService.resolve(
                        request.emotionIds()
                );

        Set<Hashtag> updatedHashtags =
                hashtagService.resolve(
                        request.hashtags()
                );

        Set<Long> updatedEmotionIds =
                updatedEmotions.stream()
                        .map(emotion -> emotion.getId())
                        .collect(Collectors.toSet());

        review.updatePublished(
                request.title(),
                request.content(),
                request.rating(),
                updatedEmotions,
                updatedHashtags
        );

        String imageThumbnail =
                imageReplaceService.replace(
                        userId,
                        review,
                        request.imageIds(),
                        request.thumbnailImageId()
                );

        String thumbnailUrl =
                imageThumbnail != null
                        ? imageThumbnail
                        : review.getBook()
                        .getThumbnailUrl();

        review.changePublishedThumbnail(
                thumbnailUrl
        );

        effectsService.apply(
                review.getBook(),
                previousRating,
                request.rating(),
                previousHashtags,
                updatedHashtags,
                !previousEmotionIds.equals(
                        updatedEmotionIds
                )
        );

        enqueueIndexChanges(
                review,
                previousHashtags,
                updatedHashtags
        );

        return new ReviewCreateResponse(
                review.getId(),
                review.getStatus()
        );
    }

    private Review findReviewForUpdate(
            Long userId,
            Long reviewId
    ) {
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

        if (!review.getUser().getId().equals(userId)) {
            throw new BusinessException(
                    ErrorCode.FORBIDDEN
            );
        }

        return review;
    }

    private void validatePublishedReview(
            Review review
    ) {
        if (review.getStatus()
                != ReviewStatus.PUBLISHED) {
            throw new BusinessException(
                    ErrorCode.INVALID_INPUT
            );
        }
    }

    private void validatePublishedRequest(
            ReviewWriteRequest request
    ) {
        if (request == null
                || request.status()
                != ReviewStatus.PUBLISHED
                || request.isbn() != null
                || request.bookId() == null) {
            throw new BusinessException(
                    ErrorCode.INVALID_INPUT
            );
        }
    }

    private void validateBook(
            Review review,
            Long requestedBookId
    ) {
        if (!review.getBook().getId()
                .equals(requestedBookId)) {
            throw new BusinessException(
                    ErrorCode.BOOK_CHANGE_NOT_ALLOWED
            );
        }
    }

    private void enqueueIndexChanges(
            Review review,
            Set<Hashtag> previousHashtags,
            Set<Hashtag> updatedHashtags
    ) {
        Set<Long> hashtagIds = new HashSet<>();

        previousHashtags.stream()
                .map(Hashtag::getId)
                .forEach(hashtagIds::add);

        updatedHashtags.stream()
                .map(Hashtag::getId)
                .forEach(hashtagIds::add);

        indexTaskService.enqueueReviewChange(
                review.getId(),
                review.getBook().getId(),
                review.getUser().getId()
        );

        indexTaskService.enqueueHashtagChanges(
                hashtagIds
        );

        eventPublisher.publishEvent(
                new ReviewSearchIndexChangedEvent(
                        review.getId(),
                        review.getBook().getId(),
                        review.getUser().getId(),
                        hashtagIds
                )
        );
    }
}