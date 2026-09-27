package com.shiori.main.repository;

import com.shiori.review.entity.Review;
import com.shiori.review.entity.ReviewStatus;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface MainCurationRepository extends Repository<Review, Long> {

    @EntityGraph(attributePaths = {"book", "user"})
    @Query("""
            select review
            from Review review
            where review.book.genre.id = :genreId
              and review.status = :status
              and review.deletedAt is null
            order by review.publishedAt desc, review.id desc
            """)
    List<Review> findLatestByGenre(
            @Param("genreId") Long genreId,
            @Param("status") ReviewStatus status,
            Pageable pageable
    );

    @EntityGraph(attributePaths = {"book", "user"})
    @Query("""
            select review
            from Review review
            join review.emotions emotion
            where emotion.id = :emotionId
              and review.status = :status
              and review.deletedAt is null
            order by review.publishedAt desc, review.id desc
            """)
    List<Review> findLatestByEmotion(
            @Param("emotionId") Long emotionId,
            @Param("status") ReviewStatus status,
            Pageable pageable
    );
}