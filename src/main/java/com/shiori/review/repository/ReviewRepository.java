package com.shiori.review.repository;

import com.shiori.review.entity.Review;
import com.shiori.review.entity.ReviewStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ReviewRepository
        extends JpaRepository<Review, Long> {

    Page<Review> findByUser_IdAndStatusAndDeletedAtIsNull(
            Long userId,
            ReviewStatus status,
            Pageable pageable
    );
}