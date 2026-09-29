package com.shiori.main.repository;

import com.shiori.review.entity.ReviewStatus;
import com.shiori.user.entity.User;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface RecommendationProfileRepository extends Repository<User, Long> {

    @Query("""
            select genre.id
            from User user
            join user.genres genre
            where user.id = :userId
            """)
    List<Long> findPreferredGenreIds(@Param("userId") Long userId);

    @Query("""
            select emotion.id
            from User user
            join user.emotions emotion
            where user.id = :userId
            """)
    List<Long> findPreferredEmotionIds(@Param("userId") Long userId);

    @Query("""
            select emotion.id as emotionId,
                   count(review.id) as selectionCount
            from Review review
            join review.emotions emotion
            where review.user.id = :userId
              and review.status = :status
              and review.deletedAt is null
            group by emotion.id
            """)
    List<EmotionFrequency> countSelectedReviewEmotions(
            @Param("userId") Long userId,
            @Param("status") ReviewStatus status
    );

    @Query("""
            select count(review.id)
            from Review review
            where review.user.id = :userId
              and review.status = :status
              and review.deletedAt is null
            """)
    long countPublishedReviews(
            @Param("userId") Long userId,
            @Param("status") ReviewStatus status
    );

    interface EmotionFrequency {
        Long getEmotionId();

        Long getSelectionCount();
    }
}