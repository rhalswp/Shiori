package com.shiori.review.service;

import com.shiori.book.entity.Book;
import com.shiori.book.service.BookSelectionService;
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
import com.shiori.notification.service.NotificationEventService;
import com.shiori.user.repository.FollowRepository;
import com.shiori.user.entity.User;
import com.shiori.user.repository.UserRepository;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class ReviewUpdateService {

    private final ReviewRepository reviewRepository;
    private final UserRepository userRepository;
    private final BookSelectionService bookSelectionService;
    private final EmotionService emotionService;
    private final HashtagService hashtagService;
    private final ReviewImageReplaceService imageReplaceService;
    private final ReviewPublishEffectsService publishEffectsService;
    private final FollowRepository followRepository;
    private final NotificationEventService notificationEventService;
    private final ReviewUpdateEffectsService updateEffectsService;
    private final SearchIndexTaskEnqueueService indexTaskService;
    private final ApplicationEventPublisher eventPublisher;

    public ReviewUpdateService(
            ReviewRepository reviewRepository,
            UserRepository userRepository,
            BookSelectionService bookSelectionService,
            EmotionService emotionService,
            HashtagService hashtagService,
            ReviewImageReplaceService imageReplaceService,
            ReviewPublishEffectsService publishEffectsService,
            ReviewUpdateEffectsService updateEffectsService,
            FollowRepository followRepository,
            NotificationEventService notificationEventService,
            SearchIndexTaskEnqueueService indexTaskService,
            ApplicationEventPublisher eventPublisher
    ) {
        this.reviewRepository = reviewRepository;
        this.userRepository = userRepository;
        this.bookSelectionService = bookSelectionService;
        this.emotionService = emotionService;
        this.hashtagService = hashtagService;
        this.imageReplaceService = imageReplaceService;
        this.publishEffectsService = publishEffectsService;
        this.updateEffectsService = updateEffectsService;
        this.followRepository = followRepository;
        this.notificationEventService =
                notificationEventService;
        this.indexTaskService = indexTaskService;
        this.eventPublisher = eventPublisher;
    }

    /** 작성자의 리뷰를 현재 상태와 요청 상태에 맞게 수정한다. */
    @Transactional
    public ReviewCreateResponse update(
            Long userId,
            Long reviewId,
            ReviewWriteRequest request
    ) {
        validateRequest(request);
        activeUserForUpdate(userId);

        Review review = findReviewForUpdate(
                userId,
                reviewId
        );

        if (review.getStatus() == ReviewStatus.DRAFT) {
            return updateDraft(
                    userId,
                    review,
                    request
            );
        }

        return updatePublished(
                userId,
                review,
                request
        );
    }

    private ReviewCreateResponse updateDraft(
            Long userId,
            Review review,
            ReviewWriteRequest request
    ) {
        Book book = bookSelectionService.resolve(
                request.bookId()
        );

        Set<com.shiori.emotion.entity.Emotion> emotions =
                emotionService.resolve(
                        valuesOrEmpty(
                                request.emotionIds()
                        )
                );

        Set<Hashtag> hashtags =
                hashtagService.resolve(
                        valuesOrEmpty(
                                request.hashtags()
                        )
                );

        try {
            review.writeDraft(
                    book,
                    request.title(),
                    request.content(),
                    request.rating(),
                    emotions,
                    hashtags,
                    review.getThumbnailUrl()
            );
        } catch (IllegalArgumentException
                 | IllegalStateException exception) {
            throw invalidInput();
        }

        String imageThumbnail =
                imageReplaceService.replace(
                        userId,
                        review,
                        request.imageIds(),
                        request.thumbnailImageId()
                );

        review.changeDraftThumbnail(
                imageThumbnail != null
                        ? imageThumbnail
                        : book == null
                        ? null
                        : book.getThumbnailUrl()
        );

        if (request.status() == ReviewStatus.DRAFT) {
            return response(review);
        }

        validatePublishFields(review);
        checkDuplicate(review, book);

        OffsetDateTime publishedAt =
                OffsetDateTime.now(ZoneOffset.UTC);

        try {
            review.publish(publishedAt);
        } catch (IllegalArgumentException
                 | IllegalStateException exception) {
            throw invalidInput();
        }

        publishEffectsService.apply(
                review.getUser(),
                book,
                review.getRating(),
                review.getHashtags(),
                publishedAt
        );

        notifyFollowers(review);

        enqueueIndexChanges(
                review,
                Set.of(),
                review.getHashtags()
        );

        return response(review);
    }

    private void notifyFollowers(
            Review review
    ) {
        Long authorId =
                review.getUser().getId();

        followRepository.findActiveFollowerIds(
                authorId
        ).forEach(followerId ->
                notificationEventService
                        .createNewReviewNotification(
                                followerId,
                                authorId,
                                review.getId()
                        )
        );
    }

    private ReviewCreateResponse updatePublished(
            Long userId,
            Review review,
            ReviewWriteRequest request
    ) {
        if (request.status() != ReviewStatus.PUBLISHED) {
            throw invalidInput();
        }

        validateBook(
                review,
                request.bookId()
        );

        short previousRating =
                review.getRating();

        Set<Hashtag> previousHashtags =
                Set.copyOf(review.getHashtags());

        Set<Long> previousEmotionIds =
                emotionIds(review);

        Set<com.shiori.emotion.entity.Emotion> updatedEmotions =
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

        try {
            review.updatePublished(
                    request.title(),
                    request.content(),
                    request.rating(),
                    updatedEmotions,
                    updatedHashtags
            );
        } catch (IllegalArgumentException
                 | IllegalStateException exception) {
            throw invalidInput();
        }

        String imageThumbnail =
                imageReplaceService.replace(
                        userId,
                        review,
                        request.imageIds(),
                        request.thumbnailImageId()
                );

        review.changePublishedThumbnail(
                imageThumbnail != null
                        ? imageThumbnail
                        : review.getBook()
                        .getThumbnailUrl()
        );

        updateEffectsService.apply(
                review.getBook(),
                previousRating,
                review.getRating(),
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

        return response(review);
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

    private void validateRequest(
            ReviewWriteRequest request
    ) {
        if (request == null
                || request.status() == null
                || request.isbn() != null) {
            throw invalidInput();
        }
    }

    private void validateBook(
            Review review,
            Long requestedBookId
    ) {
        if (requestedBookId == null) {
            throw invalidInput();
        }

        if (!review.getBook().getId()
                .equals(requestedBookId)) {
            throw new BusinessException(
                    ErrorCode.BOOK_CHANGE_NOT_ALLOWED
            );
        }
    }

    private void validatePublishFields(
            Review review
    ) {
        if (review.getBook() == null
                || review.getRating() == null
                || review.getEmotions().isEmpty()) {
            throw invalidInput();
        }
    }

    private void checkDuplicate(
            Review review,
            Book book
    ) {
        boolean duplicate = reviewRepository
                .existsByUser_IdAndBook_IdAndStatusAndDeletedAtIsNull(
                        review.getUser().getId(),
                        book.getId(),
                        ReviewStatus.PUBLISHED
                );

        if (duplicate) {
            throw new BusinessException(
                    ErrorCode.DUPLICATE_REVIEW
            );
        }
    }

    private Set<Long> emotionIds(
            Review review
    ) {
        return review.getEmotions()
                .stream()
                .map(emotion -> emotion.getId())
                .collect(Collectors.toSet());
    }

    private User activeUserForUpdate(
            Long userId
    ) {
        User user = userRepository
                .findByIdForUpdate(userId)
                .orElseThrow(
                        () -> new BusinessException(
                                ErrorCode.UNAUTHORIZED
                        )
                );

        if (user.getDeletedAt() != null) {
            throw new BusinessException(
                    ErrorCode.UNAUTHORIZED
            );
        }

        return user;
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

    private ReviewCreateResponse response(
            Review review
    ) {
        return new ReviewCreateResponse(
                review.getId(),
                review.getStatus()
        );
    }

    private <T> List<T> valuesOrEmpty(
            List<T> values
    ) {
        return values == null
                ? List.of()
                : values;
    }

    private BusinessException invalidInput() {
        return new BusinessException(
                ErrorCode.INVALID_INPUT
        );
    }
}