package com.shiori.review.repository;

import com.shiori.review.entity.Review;
import com.shiori.review.entity.ReviewStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Slice;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface ReviewRepository extends JpaRepository<Review, Long> {

    /** 같은 임시 글이 동시에 두 번 발행되지 않도록 조회하는 동안 잠근다. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select review from Review review where review.id = :id")
    Optional<Review> findForUpdateById(@Param("id") Long id);

    /** 삭제되지 않은 발행 리뷰가 같은 사용자와 도서에 있는지 확인한다. */
    boolean existsByUser_IdAndBook_IdAndStatusAndDeletedAtIsNull(
            Long userId,
            Long bookId,
            ReviewStatus status
    );

    /** 작성자의 임시 글을 요청한 크기만큼 조회한다. */
    @EntityGraph(attributePaths = "book")
    Slice<Review> findByUser_IdAndStatusAndDeletedAtIsNull(
            Long userId,
            ReviewStatus status,
            Pageable pageable
    );
}
