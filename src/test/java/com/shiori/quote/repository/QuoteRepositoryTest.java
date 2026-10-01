package com.shiori.quote.repository;

import com.shiori.quote.entity.Quote;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.jdbc.core.JdbcTemplate;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class QuoteRepositoryTest {

    @Autowired
    private QuoteRepository repository;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @BeforeEach
    void hideExistingQuotesWithinTestTransaction() {
        jdbcTemplate.update("""
                UPDATE sentences
                SET deleted_at = now()
                WHERE deleted_at IS NULL
                """);
    }

    @Test
    void returnsFiveDistinctQuotes() {
        Long userId = insertUser();
        Long bookId = insertBook();
        List<Long> candidateIds = new ArrayList<>();

        for (int i = 0; i < 7; i++) {
            candidateIds.add(
                    insertQuote(userId, bookId, "테스트 문장 " + i)
            );
        }

        List<Quote> result = repository.findRandomQuotes();

        assertThat(result).hasSize(5);
        assertThat(result)
                .extracting(Quote::getId)
                .doesNotHaveDuplicates()
                .allMatch(candidateIds::contains);
    }

    @Test
    void excludesDeletedQuotesAndWithdrawnUsers() {
        Long userId = insertUser();
        Long withdrawnUserId = insertUser();
        Long bookId = insertBook();

        Long availableId = insertQuote(userId, bookId, "노출할 문장");
        Long deletedId = insertQuote(userId, bookId, "삭제된 문장");
        insertQuote(withdrawnUserId, bookId, "탈퇴한 사용자의 문장");

        jdbcTemplate.update(
                "UPDATE sentences SET deleted_at = now() WHERE id = ?",
                deletedId
        );

        jdbcTemplate.update(
                "UPDATE users SET deleted_at = now() WHERE id = ?",
                withdrawnUserId
        );

        List<Quote> result = repository.findRandomQuotes();

        assertThat(result)
                .extracting(Quote::getId)
                .containsExactly(availableId);

        assertThat(result.getFirst().getContent())
                .isEqualTo("노출할 문장");

        assertThat(result.getFirst().getBook().getId())
                .isEqualTo(bookId);
    }

    @Test
    void returnsEmptyListWhenNoQuotesAreAvailable() {
        assertThat(repository.findRandomQuotes()).isEmpty();
    }

    private Long insertUser() {
        String suffix = UUID.randomUUID().toString()
                .replace("-", "")
                .substring(0, 12);

        return jdbcTemplate.queryForObject(
                """
                INSERT INTO users (
                    email, password, nickname, birth_year, gender
                )
                VALUES (?, 'test-password', ?, 2000, 'NONE')
                RETURNING id
                """,
                Long.class,
                "quote-" + suffix + "@example.com",
                "quote" + suffix
        );
    }

    private Long insertBook() {
        Long genreId = jdbcTemplate.queryForObject(
                "SELECT id FROM genres ORDER BY id LIMIT 1",
                Long.class
        );

        return jdbcTemplate.queryForObject(
                """
                INSERT INTO books (isbn, title, genre_id)
                VALUES (?, '문장 테스트 도서', ?)
                RETURNING id
                """,
                Long.class,
                "qt-" + UUID.randomUUID().toString().substring(0, 12),
                genreId
        );
    }

    private Long insertQuote(Long userId, Long bookId, String content) {
        return jdbcTemplate.queryForObject(
                """
                INSERT INTO sentences (user_id, book_id, content)
                VALUES (?, ?, ?)
                RETURNING id
                """,
                Long.class,
                userId,
                bookId,
                content
        );
    }
}