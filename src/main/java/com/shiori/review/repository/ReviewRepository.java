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

    /** 사용자가 같은 도서에 작성한 발행 리뷰가 있는지 확인한다. */
    boolean existsByUser_IdAndBook_IdAndStatusAndDeletedAtIsNull(
            Long userId,
            Long bookId,
            ReviewStatus status
    );

    /** 도서에 등록된 삭제되지 않은 발행 리뷰 수를 조회한다. */
    long countByBook_IdAndStatusAndDeletedAtIsNull(
            Long bookId,
            ReviewStatus status
    );

    /** 발행 리뷰에서 각 감정이 선택된 횟수를 조회한다. */
    @Query("""
            select emotion.id as emotionId,
                   count(review.id) as selectedCount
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

        long getSelectedCount();
    }
}