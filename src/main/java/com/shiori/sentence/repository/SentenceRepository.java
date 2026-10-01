package com.shiori.sentence.repository;

import com.shiori.sentence.entity.Sentence;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface SentenceRepository extends JpaRepository<Sentence, Long> {

    Optional<Sentence> findByIdAndDeletedAtIsNull(Long id);

    @Query(value = """
        SELECT s.*
        FROM sentences s
        JOIN users u ON u.id = s.user_id
        WHERE s.deleted_at IS NULL
          AND u.deleted_at IS NULL
        ORDER BY random()
        LIMIT 5
        """, nativeQuery = true)
    List<Sentence> findRandomSentences();
}