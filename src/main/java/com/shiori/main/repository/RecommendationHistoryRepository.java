package com.shiori.main.repository;

import com.shiori.book.entity.UserBook;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.util.List;

public interface RecommendationHistoryRepository
        extends Repository<UserBook, Long> {

    @Query(value = """
            SELECT DISTINCT b.genre_id
            FROM user_books ub
            JOIN books b ON b.id = ub.book_id
            WHERE ub.user_id = :userId
              AND ub.shelf_status = 'READ'
            """, nativeQuery = true)
    List<Long> findReadGenreIds(@Param("userId") Long userId);

    @Query(value = """
            SELECT be.emotion_id AS "emotionId",
                   AVG(be.merged_score) AS "averageScore"
            FROM user_books ub
            JOIN book_emotions be ON be.book_id = ub.book_id
            WHERE ub.user_id = :userId
              AND ub.shelf_status = 'READ'
            GROUP BY be.emotion_id
            """, nativeQuery = true)
    List<ReadEmotionScore> findReadEmotionScores(
            @Param("userId") Long userId
    );

    interface ReadEmotionScore {
        Long getEmotionId();

        BigDecimal getAverageScore();
    }
}