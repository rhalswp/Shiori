package com.shiori.review.repository;

import com.shiori.review.entity.Review;
import com.shiori.review.entity.ReviewStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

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
}