package com.shiori.review.repository;

import com.shiori.review.entity.Review;
import com.shiori.review.entity.ReviewStatus;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ReviewRepository extends JpaRepository<Review, Long> {

    @EntityGraph(attributePaths = "book")
    List<Review> findByUser_IdAndStatusAndDeletedAtIsNullOrderByUpdatedAtDesc(
            Long userId,
            ReviewStatus status
    );
}
