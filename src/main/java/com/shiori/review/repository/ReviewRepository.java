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

    /** 삭제 중 같은 리뷰가 변경되지 않도록 잠근다. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            select review
            from Review review
            where review.id = :reviewId
            """)
    Optional<Review> findByIdForUpdate(
            @Param("reviewId") Long reviewId
    );

    /** 도서의 삭제되지 않은 발행 리뷰 수를 조회한다. */
    long countByBook_IdAndStatusAndDeletedAtIsNull(
            Long bookId,
            ReviewStatus status
    );

    /** 발행 리뷰에서 각 감정이 선택된 횟수를 조회한다. */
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

    /** 작성자의 삭제되지 않은 임시글을 조회한다. */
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