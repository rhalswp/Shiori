package com.shiori.review.repository;

import com.shiori.review.entity.Review;
import com.shiori.review.entity.ReviewStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface ReviewRepository
        extends JpaRepository<Review, Long> {

    @Query("""
            select distinct review
            from Review review
            join fetch review.book
            join fetch review.user
            left join fetch review.hashtags
            where review.status = :status
              and review.deletedAt is null
            """)
    List<Review> findSearchableReviews(
            @Param("status") ReviewStatus status
    );

    @Query("""
            select distinct review
            from Review review
            join fetch review.book
            join fetch review.user
            left join fetch review.hashtags
            where review.status = :status
              and review.deletedAt is null
              and review.user.id = :userId
            """)
    List<Review> findSearchableReviewsByUserId(
            @Param("status") ReviewStatus status,
            @Param("userId") Long userId
    );

    Page<Review> findByUser_IdAndStatusAndDeletedAtIsNull(
            Long userId,
            ReviewStatus status,
            Pageable pageable
    );

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            select review
            from Review review
            where review.id = :reviewId
            """)
    Optional<Review> findByIdForUpdate(
            @Param("reviewId") Long reviewId
    );

    @Modifying
    @Query("""
            update Review review
            set review.bookmarkCount = review.bookmarkCount + 1
            where review.id = :reviewId
            """)
    int incrementBookmarkCount(
            @Param("reviewId") Long reviewId
    );

    @Modifying
    @Query("""
            update Review review
            set review.bookmarkCount = review.bookmarkCount - 1
            where review.id = :reviewId
              and review.bookmarkCount > 0
            """)
    int decrementBookmarkCount(
            @Param("reviewId") Long reviewId
    );

    @Query("""
            select review.bookmarkCount
            from Review review
            where review.id = :reviewId
            """)
    Optional<Integer> findBookmarkCount(
            @Param("reviewId") Long reviewId
    );
}