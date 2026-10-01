package com.shiori.main.repository;

import com.shiori.book.entity.Book;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;

import java.util.List;

public interface MainRecommendedBookRepository extends Repository<Book, Long> {

    @Query(value = """
            SELECT b.id
            FROM books b
            WHERE b.review_count >= 1
              AND b.thumbnail_url IS NOT NULL
              AND BTRIM(b.thumbnail_url) <> ''
            ORDER BY b.id
            """, nativeQuery = true)
    List<Long> findEligibleBookIds();
}