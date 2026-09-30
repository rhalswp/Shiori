package com.shiori.review.repository;

import com.shiori.review.entity.ReviewLike;
import com.shiori.review.entity.ReviewLikeId;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface ReviewLikeRepository
        extends JpaRepository<ReviewLike, ReviewLikeId> {

    boolean existsByUserIdAndReviewId(
            Long userId,
            Long reviewId
    );

    @Modifying
    @Query(
            value = """
                    INSERT INTO review_likes (
                        user_id,
                        review_id,
                        created_at
                    )
                    VALUES (
                        :userId,
                        :reviewId,
                        CURRENT_TIMESTAMP
                    )
                    ON CONFLICT (user_id, review_id) DO NOTHING
                    """,
            nativeQuery = true
    )
    int insertIfAbsent(
            @Param("userId") Long userId,
            @Param("reviewId") Long reviewId
    );

    @Modifying
    @Query("""
            delete from ReviewLike like
            where like.user.id = :userId
              and like.review.id = :reviewId
            """)
    int deleteByUserIdAndReviewId(
            @Param("userId") Long userId,
            @Param("reviewId") Long reviewId
    );

    @Query("""
        select reviewLike.review.id
        from ReviewLike reviewLike
        where reviewLike.user.id = :userId
          and reviewLike.review.id in :reviewIds
        """)
    List<Long> findReviewIdsByUserIdAndReviewIdIn(
            @Param("userId") Long userId,
            @Param("reviewIds") List<Long> reviewIds
    );
}