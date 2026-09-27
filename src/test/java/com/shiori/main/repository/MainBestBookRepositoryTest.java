package com.shiori.main.repository;

import com.shiori.book.entity.Book;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.jdbc.core.JdbcTemplate;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class MainBestBookRepositoryTest {

    @Autowired
    private MainBestBookRepository repository;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void includesEmotionScoreAtThresholdAndOrdersByScore() {
        Long genreId = firstGenreId();
        Long emotionId = jdbcTemplate.queryForObject(
                "INSERT INTO emotions (name, display_order) VALUES (?, 999) RETURNING id",
                Long.class,
                "테스트감정-" + UUID.randomUUID().toString().substring(0, 20)
        );

        Long below = insertBook(genreId, 0);
        Long at = insertBook(genreId, 0);
        Long above = insertBook(genreId, 0);

        insertEmotionScore(below, emotionId, "0.299");
        insertEmotionScore(at, emotionId, "0.300");
        insertEmotionScore(above, emotionId, "0.301");

        List<Long> ids = repository.findTop10ByEmotionId(emotionId)
                .stream()
                .map(Book::getId)
                .toList();

        assertEquals(List.of(above, at), ids);
    }

    @Test
    void returnsAtMostTenBooksByGenreInReviewCountOrder() {
        Long genreId = firstGenreId();
        List<Long> insertedIds = new ArrayList<>();

        for (int i = 0; i < 11; i++) {
            insertedIds.add(insertBook(genreId, 1_000_000 + i));
        }

        List<Long> resultIds = repository.findTop10ByGenreId(genreId)
                .stream()
                .map(Book::getId)
                .toList();

        List<Long> expectedIds = new ArrayList<>(
                insertedIds.subList(1, insertedIds.size())
        );
        java.util.Collections.reverse(expectedIds);

        assertEquals(expectedIds, resultIds);
    }

    private Long firstGenreId() {
        return jdbcTemplate.queryForObject(
                "SELECT id FROM genres ORDER BY display_order, id LIMIT 1",
                Long.class
        );
    }

    private Long insertBook(Long genreId, int reviewCount) {
        return jdbcTemplate.queryForObject(
                """
                INSERT INTO books (isbn, title, genre_id, review_count)
                VALUES (?, '베스트 책 테스트', ?, ?)
                RETURNING id
                """,
                Long.class,
                "best-" + UUID.randomUUID().toString().substring(0, 12),
                genreId,
                reviewCount
        );
    }

    private void insertEmotionScore(
            Long bookId,
            Long emotionId,
            String score
    ) {
        jdbcTemplate.update(
                """
                INSERT INTO book_emotions (book_id, emotion_id, merged_score)
                VALUES (?, ?, ?::numeric)
                """,
                bookId,
                emotionId,
                score
        );
    }
}