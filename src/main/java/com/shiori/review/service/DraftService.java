package com.shiori.review.service;

import com.shiori.global.exception.BusinessException;
import com.shiori.global.exception.ErrorCode;
import com.shiori.review.entity.Review;
import com.shiori.review.entity.ReviewStatus;
import com.shiori.review.repository.ReviewRepository;
import com.shiori.user.entity.User;
import com.shiori.user.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class DraftService {

    private final UserRepository userRepository;
    private final ReviewRepository reviewRepository;

    public DraftService(UserRepository userRepository, ReviewRepository reviewRepository) {
        this.userRepository = userRepository;
        this.reviewRepository = reviewRepository;
    }

    /** 활성 사용자만 새 임시글을 만들 수 있다. */
    @Transactional
    public Long create(Long userId) {
        User user = activeUser(userId);
        return reviewRepository.save(Review.draft(user)).getId();
    }

    /** 작성자 본인의 활성 임시글에서 제목과 본문만 수정한다. */
    @Transactional
    public void updateText(Long userId, Long reviewId, String title, String content) {
        User user = activeUser(userId);
        Review review = reviewRepository.findById(reviewId)
                .orElseThrow(() -> new BusinessException(ErrorCode.REVIEW_NOT_FOUND));
        if (review.getDeletedAt() != null) {
            throw new BusinessException(ErrorCode.RESOURCE_DELETED);
        }
        if (!user.getId().equals(review.getUser().getId())) {
            throw new BusinessException(ErrorCode.FORBIDDEN);
        }
        if (review.getStatus() != ReviewStatus.DRAFT || title != null && title.length() > 200) {
            throw new BusinessException(ErrorCode.INVALID_INPUT);
        }
        review.writeDraftText(title, content);
    }

    private User activeUser(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new BusinessException(ErrorCode.UNAUTHORIZED));
        if (user.getDeletedAt() != null) {
            throw new BusinessException(ErrorCode.UNAUTHORIZED);
        }
        return user;
    }
}
