package com.shiori.review.repository;

import com.shiori.review.entity.ReviewBookmark;
import com.shiori.review.entity.ReviewBookmarkId;
import com.shiori.review.entity.ReviewStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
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
    @Query(
            value = """
                    select bookmark
                    from ReviewBookmark bookmark
                    join fetch bookmark.review review
                    join fetch review.book
                    where bookmark.user.id = :userId
                      and review.status = :status
                      and review.deletedAt is null
                    order by bookmark.createdAt desc,
                             review.id desc
                    """,
            countQuery = """
                    select count(bookmark)
                    from ReviewBookmark bookmark
                    join bookmark.review review
                    where bookmark.user.id = :userId
                      and review.status = :status
                      and review.deletedAt is null
                    """
    )
    Page<ReviewBookmark> findLibraryBookmarks(
            @Param("userId") Long userId,
            @Param("status") ReviewStatus status,
            Pageable pageable
    );
}