package com.shiori.review.service;

import com.shiori.book.entity.Book;
import com.shiori.book.service.BookSelectionService;
import com.shiori.global.exception.BusinessException;
import com.shiori.global.exception.ErrorCode;
import com.shiori.review.dto.request.ReviewWriteRequest;
import com.shiori.review.dto.response.ReviewCreateResponse;
import com.shiori.review.entity.Review;
import com.shiori.review.entity.ReviewStatus;
import com.shiori.review.repository.ReviewRepository;
import com.shiori.user.entity.User;
import com.shiori.user.repository.UserRepository;
import com.shiori.search.event.ReviewSearchIndexChangedEvent;
import com.shiori.search.service.SearchIndexTaskEnqueueService;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class ReviewPublishService {

    private final UserRepository userRepository;
    private final ReviewRepository reviewRepository;
    private final BookSelectionService bookService;
    private final EmotionService emotionService;
    private final HashtagService hashtagService;
    private final ImageAttachService imageService;
    private final ReviewPublishEffectsService effectsService;
    private final ApplicationEventPublisher eventPublisher;
    private final SearchIndexTaskEnqueueService searchIndexTaskEnqueueService;

    public ReviewPublishService(
            UserRepository userRepository,
            ReviewRepository reviewRepository,
            BookSelectionService bookService,
            EmotionService emotionService,
            HashtagService hashtagService,
            ImageAttachService imageService,
            ReviewPublishEffectsService effectsService,
            ApplicationEventPublisher eventPublisher,
            SearchIndexTaskEnqueueService searchIndexTaskEnqueueService
    ) {
        this.userRepository = userRepository;
        this.reviewRepository = reviewRepository;
        this.bookService = bookService;
        this.emotionService = emotionService;
        this.hashtagService = hashtagService;
        this.imageService = imageService;
        this.effectsService = effectsService;
        this.eventPublisher = eventPublisher;
        this.searchIndexTaskEnqueueService = searchIndexTaskEnqueueService;
    }

    /** 요청 내용을 새 리뷰로 바로 발행한다. */
    @Transactional
    public ReviewCreateResponse publish(
            Long userId,
            ReviewWriteRequest request
    ) {
        validateRequest(request);

        User user = activeUserForUpdate(userId);

        Book book = bookService.resolveForUpdate(
                request.bookId()
        );

        checkDuplicate(userId, book);

        Review review = Review.draft(user);

        applyFields(
                review,
                book,
                request
        );

        Review saved =
                reviewRepository.save(review);

        String imageThumbnail =
                imageService.attach(
                        userId,
                        saved,
                        request.imageIds(),
                        request.thumbnailImageId()
                );

        String thumbnailUrl =
                imageThumbnail != null
                        ? imageThumbnail
                        : book.getThumbnailUrl();

        saved.changeDraftThumbnail(thumbnailUrl);

        OffsetDateTime publishedAt =
                OffsetDateTime.now(ZoneOffset.UTC);

        try {
            saved.publish(publishedAt);
        } catch (IllegalArgumentException
                 | IllegalStateException exception) {
            throw invalidReview();
        }

        effectsService.apply(
                user,
                book,
                saved.getRating(),
                saved.getHashtags(),
                publishedAt
        );

        Set<Long> hashtagIds = saved.getHashtags()
                .stream()
                .map(hashtag -> hashtag.getId())
                .collect(Collectors.toSet());

        searchIndexTaskEnqueueService.enqueueReviewChange(
                saved.getId(),
                book.getId(),
                userId
        );

        searchIndexTaskEnqueueService.enqueueHashtagChanges(
                hashtagIds
        );

        eventPublisher.publishEvent(
                new ReviewSearchIndexChangedEvent(
                        saved.getId(),
                        book.getId(),
                        userId,
                        hashtagIds
                )
        );
        return new ReviewCreateResponse(
                saved.getId(),
                saved.getStatus()
        );
    }

    private void validateRequest(
            ReviewWriteRequest request
    ) {
        if (request == null
                || request.status()
                != ReviewStatus.PUBLISHED
                || request.isbn() != null) {
            throw invalidReview();
        }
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

    private void checkDuplicate(
            Long userId,
            Book book
    ) {
        if (book == null) {
            return;
        }

        boolean exists = reviewRepository
                .existsByUser_IdAndBook_IdAndStatusAndDeletedAtIsNull(
                        userId,
                        book.getId(),
                        ReviewStatus.PUBLISHED
                );

        if (exists) {
            throw new BusinessException(
                    ErrorCode.DUPLICATE_REVIEW
            );
        }
    }

    private void applyFields(
            Review review,
            Book book,
            ReviewWriteRequest request
    ) {
        try {
            review.writeDraftText(
                    request.title(),
                    request.content()
            );

            review.changeDraftBook(book);

            review.changeDraftRating(
                    request.rating()
            );

            review.changeDraftEmotions(
                    emotionService.resolve(
                            emptyIfNull(
                                    request.emotionIds()
                            )
                    )
            );

            review.changeDraftHashtags(
                    hashtagService.resolve(
                            emptyIfNull(
                                    request.hashtags()
                            )
                    )
            );
        } catch (IllegalArgumentException
                 | IllegalStateException exception) {
            throw invalidReview();
        }
    }

    private <T> List<T> emptyIfNull(
            List<T> values
    ) {
        return values == null
                ? List.of()
                : values;
    }

    private BusinessException invalidReview() {
        return new BusinessException(
                ErrorCode.INVALID_INPUT,
                Map.of(
                        "review",
                        "제목, 본문, 도서, 별점, 감정을 확인해 주세요."
                )
        );
    }
}