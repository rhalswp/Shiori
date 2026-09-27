package com.shiori.main.repository;

import com.shiori.book.entity.Book;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface MainBestBookRepository extends Repository<Book, Long> {

    @Query(value = """
            SELECT b.*
            FROM books b
            WHERE b.genre_id = :genreId
            ORDER BY b.review_count DESC,
                     CASE
                         WHEN b.rating_count = 0 THEN 0
                         ELSE b.rating_sum::numeric / b.rating_count
                     END DESC,
                     b.wish_count DESC,
                     b.id ASC
            LIMIT 10
            """, nativeQuery = true)
    List<Book> findTop10ByGenreId(@Param("genreId") Long genreId);

    @Query(value = """
        SELECT b.*
        FROM books b
        JOIN book_emotions be ON be.book_id = b.id
        WHERE be.emotion_id = :emotionId
          AND be.merged_score >= 0.3
        ORDER BY be.merged_score DESC,
                 b.review_count DESC,
                 CASE
                     WHEN b.rating_count = 0 THEN 0
                     ELSE b.rating_sum::numeric / b.rating_count
                 END DESC,
                 b.wish_count DESC,
                 b.id ASC
        LIMIT 10
        """, nativeQuery = true)
    List<Book> findTop10ByEmotionId(@Param("emotionId") Long emotionId);
}