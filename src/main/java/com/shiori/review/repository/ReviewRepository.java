package com.shiori.review.repository;

import com.shiori.review.entity.Review;
import com.shiori.review.entity.ReviewStatus;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ReviewRepository
        extends JpaRepository<Review, Long> {

    /** 사용자가 같은 도서에 작성한 발행 리뷰가 있는지 확인한다. */
    boolean existsByUser_IdAndBook_IdAndStatusAndDeletedAtIsNull(
            Long userId,
            Long bookId,
            ReviewStatus status
    );
}