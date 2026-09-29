package com.shiori.main.repository;

import com.shiori.book.entity.Book;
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
class RecommendationCandidateRepositoryTest {

    @Autowired
    private RecommendationCandidateRepository repository;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void excludesReadAndReviewedBooksFromCandidatesAndFallback() {
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        Long genreId = jdbcTemplate.queryForObject(
                "SELECT id FROM genres WHERE code <> -1 ORDER BY id LIMIT 1",
                Long.class
        );
        Long userId = jdbcTemplate.queryForObject(
                """
                INSERT INTO users (email, password, nickname, birth_year)
                VALUES (?, 'encoded', ?, 2000)
                RETURNING id
                """,
                Long.class,
                "candidate-" + suffix + "@example.com",
                "candidate-" + suffix
        );

        jdbcTemplate.update(
                "INSERT INTO user_genres (user_id, genre_id) VALUES (?, ?)",
                userId, genreId
        );

        Long eligible = insertBook("candidate-" + suffix + "-1", genreId);
        Long read = insertBook("candidate-" + suffix + "-2", genreId);
        Long reviewed = insertBook("candidate-" + suffix + "-3", genreId);

        jdbcTemplate.update(
                """
                INSERT INTO user_books (user_id, book_id, shelf_status, read_at)
                VALUES (?, ?, 'READ', now())
                """,
                userId, read
        );
        jdbcTemplate.update(
                """
                INSERT INTO reviews
                    (user_id, book_id, title, content, rating, status, published_at)
                VALUES (?, ?, '제목', '본문', 8, 'PUBLISHED', now())
                """,
                userId, reviewed
        );

        assertContainsOnlyEligible(
                repository.findCandidates(userId, false),
                eligible, read, reviewed
        );
        assertContainsOnlyEligible(
                repository.findPopularCandidates(userId),
                eligible, read, reviewed
        );
    }

    private Long insertBook(String isbn, Long genreId) {
        return jdbcTemplate.queryForObject(
                """
                INSERT INTO books (isbn, title, genre_id, review_count)
                VALUES (?, '추천 후보 테스트 도서', ?, 1000000)
                RETURNING id
                """,
                Long.class,
                isbn, genreId
        );
    }

    private void assertContainsOnlyEligible(
            List<Book> books,
            Long eligible,
            Long read,
            Long reviewed
    ) {
        List<Long> ids = books.stream().map(Book::getId).toList();

        assertTrue(ids.contains(eligible));
        assertFalse(ids.contains(read));
        assertFalse(ids.contains(reviewed));
    }
}