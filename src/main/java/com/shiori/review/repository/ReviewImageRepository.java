package com.shiori.review.repository;

import com.shiori.review.entity.ReviewImage;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Set;

public interface ReviewImageRepository
        extends JpaRepository<ReviewImage, Long> {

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
}