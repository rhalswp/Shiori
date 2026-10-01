package com.shiori.quote.repository;

import com.shiori.quote.entity.Quote;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface QuoteRepository extends JpaRepository<Quote, Long> {

    Optional<Quote> findByIdAndDeletedAtIsNull(Long id);

    @Query(value = """
        SELECT s.*
        FROM sentences s
        JOIN users u ON u.id = s.user_id
        WHERE s.deleted_at IS NULL
          AND u.deleted_at IS NULL
        ORDER BY random()
        LIMIT 5
        """, nativeQuery = true)
    List<Quote> findRandomQuotes();
}