package com.shiori.sentence.repository;

import com.shiori.sentence.entity.Sentence;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface SentenceRepository
        extends JpaRepository<Sentence, Long> {

    Optional<Sentence> findByIdAndDeletedAtIsNull(
            Long id
    );

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            select sentence
            from Sentence sentence
            join fetch sentence.user
            where sentence.id = :sentenceId
            """)
    Optional<Sentence> findForUpdate(
            @Param("sentenceId") Long sentenceId
    );

    @Query(value = """
            SELECT s.id AS "id",
                   s.content AS "content",
                   u.id AS "authorId",
                   u.nickname AS "authorNickname",
                   b.id AS "bookId",
                   b.title AS "bookTitle"
            FROM sentences s
            JOIN users u ON u.id = s.user_id
            JOIN books b ON b.id = s.book_id
            WHERE s.book_id = :bookId
              AND s.deleted_at IS NULL
              AND u.deleted_at IS NULL
            ORDER BY random()
            LIMIT 5
            """, nativeQuery = true)
    List<SentenceSummary> findRandomByBookId(
            @Param("bookId") Long bookId
    );

    @Query(value = """
            SELECT s.id AS "id",
                   s.content AS "content",
                   u.id AS "authorId",
                   u.nickname AS "authorNickname",
                   b.id AS "bookId",
                   b.title AS "bookTitle"
            FROM sentences s
            JOIN users u ON u.id = s.user_id
            JOIN books b ON b.id = s.book_id
            WHERE s.user_id = :userId
              AND s.deleted_at IS NULL
              AND u.deleted_at IS NULL
            ORDER BY s.created_at DESC,
                     s.id DESC
            """, nativeQuery = true)
    List<SentenceSummary> findByUserId(
            @Param("userId") Long userId
    );

    @Query(value = """
            SELECT s.id AS "id",
                   s.content AS "content",
                   u.id AS "authorId",
                   u.nickname AS "authorNickname",
                   b.id AS "bookId",
                   b.title AS "bookTitle"
            FROM sentences s
            JOIN users u ON u.id = s.user_id
            JOIN books b ON b.id = s.book_id
            WHERE s.deleted_at IS NULL
              AND u.deleted_at IS NULL
            ORDER BY random()
            LIMIT 5
            """, nativeQuery = true)
    List<SentenceSummary> findRandomSentences();
}