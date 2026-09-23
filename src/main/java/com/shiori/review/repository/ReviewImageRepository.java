package com.shiori.review.repository;

import com.shiori.review.entity.ReviewImage;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

public interface ReviewImageRepository
        extends JpaRepository<ReviewImage, Long> {

    Optional<ReviewImage> findByIdAndUserIdAndReviewIsNull(
            Long imageId,
            Long userId
    );

    long countByUserIdAndReviewIsNull(Long userId);

    @Query(
            value = """
                    SELECT *
                    FROM review_images
                    WHERE review_id IS NULL
                      AND created_at < :cutoff
                    ORDER BY created_at, id
                    LIMIT 100
                    FOR UPDATE SKIP LOCKED
                    """,
            nativeQuery = true
    )
    List<ReviewImage> findExpiredForCleanup(
            @Param("cutoff") OffsetDateTime cutoff
    );
}