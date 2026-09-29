package com.shiori.review.repository;

import com.shiori.review.entity.ReviewBookmark;
import com.shiori.review.entity.ReviewBookmarkId;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface ReviewBookmarkRepository
        extends JpaRepository<ReviewBookmark, ReviewBookmarkId> {

    boolean existsByUserIdAndReviewId(Long userId, Long reviewId);

    @Modifying
    @Query(
            value = """
                    INSERT INTO review_bookmarks (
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
            DELETE FROM ReviewBookmark bookmark
            WHERE bookmark.user.id = :userId
              AND bookmark.review.id = :reviewId
            """)
    int deleteByUserIdAndReviewId(
            @Param("userId") Long userId,
            @Param("reviewId") Long reviewId
    );

    @Query("""
        select bookmark.review.id
        from ReviewBookmark bookmark
        where bookmark.user.id = :userId
          and bookmark.review.id in :reviewIds
        """)
    List<Long> findReviewIdsByUserIdAndReviewIdIn(
            @Param("userId") Long userId,
            @Param("reviewIds") List<Long> reviewIds
    );
}