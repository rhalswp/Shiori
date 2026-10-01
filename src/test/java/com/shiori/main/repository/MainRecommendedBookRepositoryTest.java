package com.shiori.main.repository;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.jdbc.core.JdbcTemplate;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class MainRecommendedBookRepositoryTest {

    @Autowired
    private MainRecommendedBookRepository repository;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void includesOnlyBooksWithCoverAndPublishedReviewCount() {
        Long genreId = jdbcTemplate.queryForObject(
                "SELECT id FROM genres ORDER BY id LIMIT 1",
                Long.class
        );

        Long eligible = insertBook(genreId, 1, "https://example.com/cover.jpg");
        Long noReviews = insertBook(genreId, 0, "https://example.com/cover.jpg");
        Long nullCover = insertBook(genreId, 1, null);
        Long emptyCover = insertBook(genreId, 1, "");
        Long blankCover = insertBook(genreId, 1, "   ");

        List<Long> result = repository.findEligibleBookIds();

        assertTrue(result.contains(eligible));
        assertFalse(result.contains(noReviews));
        assertFalse(result.contains(nullCover));
        assertFalse(result.contains(emptyCover));
        assertFalse(result.contains(blankCover));
    }

    private Long insertBook(
            Long genreId,
            int reviewCount,
            String thumbnailUrl
    ) {
        return jdbcTemplate.queryForObject(
                """
                INSERT INTO books (
                    isbn, title, genre_id, review_count, thumbnail_url
                )
                VALUES (?, '추천 도서 테스트', ?, ?, ?)
                RETURNING id
                """,
                Long.class,
                "rec-" + UUID.randomUUID().toString().substring(0, 12),
                genreId,
                reviewCount,
                thumbnailUrl
        );
    }
}