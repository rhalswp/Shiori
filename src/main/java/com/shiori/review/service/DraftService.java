package com.shiori.review.service;

import com.shiori.global.exception.BusinessException;
import com.shiori.global.exception.ErrorCode;
import com.shiori.review.entity.Review;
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
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new BusinessException(ErrorCode.UNAUTHORIZED));
        if (user.getDeletedAt() != null) {
            throw new BusinessException(ErrorCode.UNAUTHORIZED);
        }
        return reviewRepository.save(Review.draft(user)).getId();
    }
}
