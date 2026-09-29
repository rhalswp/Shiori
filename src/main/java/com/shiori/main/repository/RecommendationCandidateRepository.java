package com.shiori.main.repository;

import com.shiori.book.entity.Book;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface RecommendationCandidateRepository extends Repository<Book, Long> {

    @Query(value = """
        SELECT b.*
        FROM books b
        WHERE (
            EXISTS (
                SELECT 1
                FROM user_genres ug
                WHERE ug.user_id = :userId
                  AND ug.genre_id = b.genre_id
            )
            OR EXISTS (
                SELECT 1
                FROM user_emotions ue
                JOIN book_emotions be
                  ON be.emotion_id = ue.emotion_id
                 AND be.book_id = b.id
                WHERE ue.user_id = :userId
                  AND be.merged_score > 0
            )
            OR (
                :includeHistory = true
                AND (
                    EXISTS (
                        SELECT 1
                        FROM user_books ub
                        JOIN books read_book ON read_book.id = ub.book_id
                        WHERE ub.user_id = :userId
                          AND ub.shelf_status = 'READ'
                          AND read_book.genre_id = b.genre_id
                    )
                    OR EXISTS (
                        SELECT 1
                        FROM user_books ub
                        JOIN book_emotions read_emotion
                          ON read_emotion.book_id = ub.book_id
                        JOIN book_emotions candidate_emotion
                          ON candidate_emotion.book_id = b.id
                         AND candidate_emotion.emotion_id =
                             read_emotion.emotion_id
                        WHERE ub.user_id = :userId
                          AND ub.shelf_status = 'READ'
                          AND read_emotion.merged_score > 0
                          AND candidate_emotion.merged_score > 0
                    )
                )
            )
        )
          AND NOT EXISTS (
              SELECT 1
              FROM user_books ub
              WHERE ub.user_id = :userId
                AND ub.book_id = b.id
                AND ub.shelf_status = 'READ'
          )
          AND NOT EXISTS (
              SELECT 1
              FROM reviews r
              WHERE r.user_id = :userId
                AND r.book_id = b.id
                AND r.status = 'PUBLISHED'
                AND r.deleted_at IS NULL
          )
        ORDER BY b.review_count DESC, b.id ASC
        LIMIT 50
        """, nativeQuery = true)

    List<Book> findCandidates(
            @Param("userId") Long userId,
            @Param("includeHistory") boolean includeHistory
    );

    @Query(value = """
        SELECT b.*
        FROM books b
        WHERE NOT EXISTS (
            SELECT 1
            FROM user_books ub
            WHERE ub.user_id = :userId
              AND ub.book_id = b.id
              AND ub.shelf_status = 'READ'
        )
          AND NOT EXISTS (
              SELECT 1
              FROM reviews r
              WHERE r.user_id = :userId
                AND r.book_id = b.id
                AND r.status = 'PUBLISHED'
                AND r.deleted_at IS NULL
          )
        ORDER BY b.review_count DESC,
                 CASE
                     WHEN b.rating_count = 0 THEN 0
                     ELSE b.rating_sum::numeric / b.rating_count
                 END DESC,
                 b.id ASC
        LIMIT 50
        """, nativeQuery = true)
    List<Book> findPopularCandidates(@Param("userId") Long userId);
}
