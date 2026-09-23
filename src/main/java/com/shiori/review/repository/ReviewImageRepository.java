package com.shiori.review.repository;

import com.shiori.review.entity.ReviewImage;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface ReviewImageRepository
        extends JpaRepository<ReviewImage, Long> {

    Optional<ReviewImage> findByIdAndUserIdAndReviewIsNull(
            Long imageId,
            Long userId
    );

    long countByUserIdAndReviewIsNull(Long userId);
}
