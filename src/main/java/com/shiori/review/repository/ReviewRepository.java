package com.shiori.review.repository;

import com.shiori.review.entity.Review;
import com.shiori.review.entity.ReviewStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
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

    @Query("""
        select distinct review
        from Review review
        join fetch review.book
        join fetch review.user
        left join fetch review.hashtags
        where review.id = :reviewId
          and review.status = :status
          and review.deletedAt is null
        """)
    Optional<Review> findSearchableReviewById(
            @Param("reviewId") Long reviewId,
            @Param("status") ReviewStatus status
    );

    @Query("""
        select distinct review
        from Review review
        join fetch review.book
        join fetch review.user
        left join fetch review.hashtags
        where review.book.id = :bookId
          and review.status = :status
          and review.deletedAt is null
        """)
    List<Review> findSearchableReviewsByBookId(
            @Param("bookId") Long bookId,
            @Param("status") ReviewStatus status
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

    long countByBook_IdAndStatusAndDeletedAtIsNull(
            Long bookId,
            ReviewStatus status
    );

    @Query("""
            select
                emotion.id as emotionId,
                count(review.id) as pickedCount
            from Review review
            join review.emotions emotion
            where review.book.id = :bookId
              and review.status = :status
              and review.deletedAt is null
            group by emotion.id
            """)
    List<EmotionCount> countEmotions(
            @Param("bookId") Long bookId,
            @Param("status") ReviewStatus status
    );

    Page<Review> findByUser_IdAndStatusAndDeletedAtIsNull(
            Long userId,
            ReviewStatus status,
            Pageable pageable
    );

    interface EmotionCount {

        Long getEmotionId();

        long getPickedCount();
    }
}