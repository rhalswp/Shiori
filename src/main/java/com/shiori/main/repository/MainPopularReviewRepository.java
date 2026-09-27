package com.shiori.main.repository;

import com.shiori.review.entity.Review;
import com.shiori.review.entity.ReviewStatus;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

import java.time.OffsetDateTime;
import java.util.Collection;
import java.util.List;

public interface MainPopularReviewRepository extends Repository<Review, Long> {

    @Query(value = """
            SELECT r.id
            FROM reviews r
            WHERE r.status = 'PUBLISHED'
              AND r.deleted_at IS NULL
              AND r.published_at >= :since
              AND r.published_at <= :now
            ORDER BY
              (r.like_count::bigint
                + r.bookmark_count::bigint * 2
                + r.comment_count::bigint * 3) DESC,
              r.published_at DESC,
              r.id DESC
            LIMIT 30
            """, nativeQuery = true)
    List<Long> findTopCandidates(
            @Param("since") OffsetDateTime since,
            @Param("now") OffsetDateTime now
    );

    @EntityGraph(attributePaths = {"book", "user"})
    List<Review> findByIdInAndStatusAndDeletedAtIsNull(
            Collection<Long> ids,
            ReviewStatus status
    );
}
