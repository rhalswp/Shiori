package com.shiori.review.repository;

import com.shiori.review.entity.ReviewImage;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.Set;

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

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            SELECT image
            FROM ReviewImage image
            WHERE image.id IN :imageIds
              AND image.user.id = :userId
              AND image.review IS NULL
            ORDER BY image.id
            """)
    List<ReviewImage> findAvailableForUpdate(
            @Param("imageIds") Set<Long> imageIds,
            @Param("userId") Long userId
    );

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            SELECT image
            FROM ReviewImage image
            WHERE image.review.id = :reviewId
            ORDER BY image.displayOrder, image.id
            """)
    List<ReviewImage> findAttachedForUpdate(
            @Param("reviewId") Long reviewId
    );

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            SELECT image
            FROM ReviewImage image
            WHERE image.id = :imageId
            """)
    Optional<ReviewImage> findForDelete(
            @Param("imageId") Long imageId
    );

    List<ReviewImage> findByReview_IdOrderByDisplayOrderAscIdAsc(
            Long reviewId
    );
}