package com.shiori.review.service;

import com.shiori.book.service.BookReadService;
import com.shiori.global.exception.BusinessException;
import com.shiori.global.exception.ErrorCode;
import com.shiori.review.dto.request.ReviewCreateRequest;
import com.shiori.review.dto.response.ReviewCreateResponse;
import com.shiori.review.entity.Review;
import com.shiori.review.entity.ReviewStatus;
import com.shiori.review.repository.ReviewRepository;
import com.shiori.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class ReviewPublishService {

    private final UserRepository userRepository;
    private final ReviewRepository reviewRepository;
    private final BookReadService bookReadService;
    private final ReviewDraftCommandService draftCommandService;

    /** 작성자의 임시 글을 발행하고 같은 거래에서 도서를 읽음으로 기록한다. */
    @Transactional
    public ReviewCreateResponse publish(Long userId, Long reviewId, ReviewCreateRequest request) {
        if (request.status() != ReviewStatus.PUBLISHED) {
            throw new BusinessException(ErrorCode.INVALID_INPUT,
                    Map.of("status", "발행 상태를 입력해 주세요."));
        }
        userRepository.findById(userId)
                .filter(user -> user.getDeletedAt() == null)
                .orElseThrow(() -> new BusinessException(ErrorCode.UNAUTHORIZED));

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

        // 요청한 내용을 먼저 적용한 뒤 발행 필수 항목을 검증한다.
        draftCommandService.writeDraftFields(review, request);
        OffsetDateTime publishedAt = OffsetDateTime.now(ZoneOffset.UTC);
        try {
            review.publish(publishedAt);
        } catch (IllegalStateException exception) {
            throw new BusinessException(ErrorCode.INVALID_INPUT,
                    Map.of("review", "제목, 본문, 도서, 별점, 감정을 확인해 주세요."));
        }
        bookReadService.markRead(review.getUser(), review.getBook(), publishedAt);
        return new ReviewCreateResponse(review.getId(), review.getStatus());
    }
}
