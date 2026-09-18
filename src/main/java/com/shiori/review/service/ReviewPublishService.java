package com.shiori.review.service;

import com.shiori.book.entity.Book;
import com.shiori.book.service.BookEmotionStatsService;
import com.shiori.book.service.BookReadService;
import com.shiori.global.exception.BusinessException;
import com.shiori.global.exception.ErrorCode;
import com.shiori.review.dto.request.ReviewCreateRequest;
import com.shiori.review.dto.response.ReviewCreateResponse;
import com.shiori.review.entity.Review;
import com.shiori.review.entity.ReviewStatus;
import com.shiori.review.repository.ReviewRepository;
import com.shiori.user.entity.User;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class ReviewPublishService {

    private final EntityManager entityManager;
    private final ReviewRepository reviewRepository;
    private final BookReadService bookReadService;
    private final BookEmotionStatsService bookEmotionStatsService;
    private final ReviewDraftCommandService draftCommandService;

    /** 임시 글을 저장하지 않고 요청 내용을 바로 발행한다. */
    @Transactional
    public ReviewCreateResponse createPublished(Long userId, ReviewCreateRequest request) {
        validatePublishedStatus(request);
        User user = lockActiveUser(userId);
        Review review = reviewRepository.save(Review.draft(user));
        return finishPublish(userId, review, request);
    }

    /** 작성자의 기존 임시 글에 요청 내용을 반영해 발행한다. */
    @Transactional
    public ReviewCreateResponse publish(Long userId, Long reviewId, ReviewCreateRequest request) {
        validatePublishedStatus(request);
        lockActiveUser(userId);

        Review review = reviewRepository.findForUpdateById(reviewId)
                .orElseThrow(() -> new BusinessException(ErrorCode.INVALID_INPUT,
                        Map.of("reviewId", "리뷰를 찾을 수 없습니다.")));
        if (review.getDeletedAt() != null) {
            throw new BusinessException(ErrorCode.RESOURCE_DELETED);
        }
        if (!review.getUser().getId().equals(userId)) {
            throw new BusinessException(ErrorCode.FORBIDDEN);
        }
        if (review.getStatus() != ReviewStatus.DRAFT) {
            throw new BusinessException(ErrorCode.INVALID_INPUT,
                    Map.of("status", "임시 글만 발행할 수 있습니다."));
        }
        return finishPublish(userId, review, request);
    }

    private void validatePublishedStatus(ReviewCreateRequest request) {
        if (request.status() != ReviewStatus.PUBLISHED) {
            throw new BusinessException(ErrorCode.INVALID_INPUT,
                    Map.of("status", "발행 상태를 입력해 주세요."));
        }
    }

    private User lockActiveUser(Long userId) {
        // 같은 사용자의 동시 발행 요청을 순서대로 처리해 중복 검사를 보장한다.
        User user = entityManager.find(User.class, userId, LockModeType.PESSIMISTIC_WRITE);
        if (user == null || user.getDeletedAt() != null) {
            throw new BusinessException(ErrorCode.UNAUTHORIZED);
        }
        return user;
    }

    private ReviewCreateResponse finishPublish(
            Long userId, Review review, ReviewCreateRequest request
    ) {
        // 두 발행 경로에서 같은 필드 검증과 부수효과를 적용한다.
        draftCommandService.writeDraftFields(review, request);
        Book book = review.getBook();
        if (book != null) {
            // 같은 책의 동시 발행이 리뷰 수와 감정 비율을 덮어쓰지 않도록 잠근다.
            entityManager.lock(book, LockModeType.PESSIMISTIC_WRITE);
        }
        if (book != null
                && reviewRepository.existsByUser_IdAndBook_IdAndStatusAndDeletedAtIsNull(
                        userId, review.getBook().getId(), ReviewStatus.PUBLISHED)) {
            throw new BusinessException(ErrorCode.DUPLICATE_REVIEW);
        }
        OffsetDateTime publishedAt = OffsetDateTime.now(ZoneOffset.UTC);
        try {
            review.publish(publishedAt);
        } catch (IllegalStateException exception) {
            throw new BusinessException(ErrorCode.INVALID_INPUT,
                    Map.of("review", "제목, 본문, 도서, 별점, 감정을 확인해 주세요."));
        }
        bookReadService.markRead(review.getUser(), book, publishedAt);
        bookEmotionStatsService.refresh(book);
        return new ReviewCreateResponse(review.getId(), review.getStatus());
    }
}
