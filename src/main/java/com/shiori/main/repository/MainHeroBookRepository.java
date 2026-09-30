package com.shiori.main.repository;

import com.shiori.book.entity.Book;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

import java.time.OffsetDateTime;
import java.util.List;

public interface MainHeroBookRepository extends Repository<Book, Long> {

    @Query(value = """
            SELECT b.*
            FROM books b
            JOIN (
                SELECT book_id, COUNT(*) AS recent_read_count
                FROM user_books
                WHERE shelf_status = 'READ'
                  AND read_at >= :fromInclusive
                  AND read_at < :toExclusive
                GROUP BY book_id
            ) recent ON recent.book_id = b.id
            ORDER BY recent.recent_read_count DESC,
                     b.review_count DESC,
                     b.id ASC
            LIMIT 10
            """, nativeQuery = true)
    List<Book> findRecentlyReadCandidates(
            @Param("fromInclusive") OffsetDateTime fromInclusive,
            @Param("toExclusive") OffsetDateTime toExclusive
    );

    @Query(value = """
            SELECT g.id
            FROM genres g
            WHERE g.code <> -1
              AND EXISTS (
                  SELECT 1
                  FROM books b
                  WHERE b.genre_id = g.id
              )
            ORDER BY g.id
            """, nativeQuery = true)
    List<Long> findEligibleGenreIds();

    @Query(value = """
            SELECT e.id
            FROM emotions e
            WHERE EXISTS (
                SELECT 1
                FROM book_emotions be
                WHERE be.emotion_id = e.id
                  AND be.merged_score >= 0.3
            )
            ORDER BY e.id
            """, nativeQuery = true)
    List<Long> findEligibleEmotionIds();
}