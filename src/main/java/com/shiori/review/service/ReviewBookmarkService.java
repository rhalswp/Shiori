package com.shiori.review.service;

import com.shiori.global.exception.BusinessException;
import com.shiori.global.exception.ErrorCode;
import com.shiori.review.entity.Review;
import com.shiori.review.entity.ReviewStatus;
import com.shiori.review.repository.ReviewBookmarkRepository;
import com.shiori.review.repository.ReviewRepository;
import com.shiori.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class ReviewBookmarkService {

    private final UserRepository userRepository;
    private final ReviewRepository reviewRepository;
    private final ReviewBookmarkRepository bookmarkRepository;

    /** 새 저장 기록이 생긴 경우에만 발행 리뷰의 저장 수를 증가시킨다. */
    @Transactional
    public int save(Long userId, Long reviewId) {
        if (userId == null || userRepository.findById(userId)
                .filter(user -> user.getDeletedAt() == null).isEmpty()) {
            throw new BusinessException(ErrorCode.UNAUTHORIZED);
        }
        Review review = reviewRepository.findForUpdateById(reviewId)
                .orElseThrow(() -> new BusinessException(ErrorCode.REVIEW_NOT_FOUND));
        if (review.getDeletedAt() != null) {
            throw new BusinessException(ErrorCode.RESOURCE_DELETED);
        }
        if (review.getStatus() != ReviewStatus.PUBLISHED) {
            throw new BusinessException(ErrorCode.REVIEW_NOT_FOUND);
        }

        int inserted = bookmarkRepository.insertIfAbsent(userId, reviewId);
        if (inserted == 1 && reviewRepository.incrementBookmarkCount(reviewId) != 1) {
            throw new IllegalStateException("저장한 리뷰의 저장 수를 갱신할 수 없습니다.");
        }
        return reviewRepository.findById(reviewId).orElseThrow().getBookmarkCount();
    }
}
