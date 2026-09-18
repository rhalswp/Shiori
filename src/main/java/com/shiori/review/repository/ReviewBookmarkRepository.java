package com.shiori.review.repository;

import com.shiori.review.entity.ReviewBookmark;
import com.shiori.review.entity.ReviewBookmarkId;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/** 사용자와 리뷰 번호를 함께 사용해 저장 기록을 읽고 쓴다. */
public interface ReviewBookmarkRepository
        extends JpaRepository<ReviewBookmark, ReviewBookmarkId> {

    /** 같은 사용자가 같은 리뷰를 다시 저장하면 기존 기록을 그대로 둔다. */
    @Modifying
    @Query(value = """
            INSERT INTO review_bookmarks (user_id, review_id)
            VALUES (:userId, :reviewId)
            ON CONFLICT (user_id, review_id) DO NOTHING
            """, nativeQuery = true)
    int insertIfAbsent(@Param("userId") Long userId, @Param("reviewId") Long reviewId);
}
