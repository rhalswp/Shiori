package com.shiori.main.repository;

import com.shiori.book.entity.Book;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.jdbc.core.JdbcTemplate;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class MainHeroBookRepositoryTest {

    @Autowired
    private MainHeroBookRepository repository;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void ranksBooksByReadsWithinDateRange() {
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        Long genreId = jdbcTemplate.queryForObject(
                "SELECT id FROM genres WHERE code <> -1 ORDER BY id LIMIT 1",
                Long.class
        );

        Long first = insertBook("hero-" + suffix + "-1", genreId);
        Long second = insertBook("hero-" + suffix + "-2", genreId);
        Long old = insertBook("hero-" + suffix + "-3", genreId);

        Long user1 = insertUser(suffix + "a");
        Long user2 = insertUser(suffix + "b");
        Long user3 = insertUser(suffix + "c");

        OffsetDateTime readAt = OffsetDateTime.now(ZoneOffset.UTC).plusYears(1);

        insertRead(user1, first, readAt);
        insertRead(user2, first, readAt);
        insertRead(user3, second, readAt);
        insertRead(user1, old, readAt.minusDays(8));

        List<Long> result = repository.findRecentlyReadCandidates(
                        readAt.minusMinutes(1),
                        readAt.plusMinutes(1)
                ).stream()
                .map(Book::getId)
                .toList();

        assertEquals(List.of(first, second), result);
    }

    private Long insertBook(String isbn, Long genreId) {
        return jdbcTemplate.queryForObject(
                """
                INSERT INTO books (isbn, title, genre_id)
                VALUES (?, '히어로 테스트 도서', ?)
                RETURNING id
                """,
                Long.class,
                isbn,
                genreId
        );
    }

    private Long insertUser(String suffix) {
        return jdbcTemplate.queryForObject(
                """
                INSERT INTO users (email, password, nickname, birth_year)
                VALUES (?, 'encoded', ?, 2000)
                RETURNING id
                """,
                Long.class,
                "hero-" + suffix + "@example.com",
                "hero-" + suffix
        );
    }

    private void insertRead(Long userId, Long bookId, OffsetDateTime readAt) {
        jdbcTemplate.update(
                """
                INSERT INTO user_books (user_id, book_id, shelf_status, read_at)
                VALUES (?, ?, 'READ', ?)
                """,
                userId,
                bookId,
                readAt
        );
    }
}