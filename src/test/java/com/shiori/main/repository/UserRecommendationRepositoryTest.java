package com.shiori.main.repository;

import com.shiori.book.entity.Book;
import com.shiori.main.entity.RecommendationStrategy;
import com.shiori.main.entity.UserRecommendation;
import com.shiori.user.entity.User;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.data.domain.PageRequest;
import org.springframework.jdbc.core.JdbcTemplate;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class UserRecommendationRepositoryTest {

    @Autowired
    private UserRecommendationRepository repository;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private EntityManager entityManager;

    @Test
    void savesReadsAndDeletesRecommendation() {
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
                "recommend-" + suffix + "@example.com",
                "recommend-" + suffix
        );
        Long bookId = jdbcTemplate.queryForObject(
                """
                INSERT INTO books (isbn, title, genre_id)
                VALUES (?, '추천 저장 테스트 도서', ?)
                RETURNING id
                """,
                Long.class,
                "recommend-" + suffix,
                genreId
        );

        User user = entityManager.getReference(User.class, userId);
        Book book = entityManager.getReference(Book.class, bookId);
        OffsetDateTime now = OffsetDateTime.now(ZoneOffset.UTC);

        repository.saveAll(List.of(UserRecommendation.create(
                user,
                book,
                new BigDecimal("0.7500"),
                RecommendationStrategy.PREFERENCE,
                now
        )));
        entityManager.flush();
        entityManager.clear();

        List<UserRecommendation> active = repository.findActiveByUserId(
                userId, now.plusMinutes(1), PageRequest.of(0, 1)
        );

        assertEquals(1, active.size());
        assertEquals(bookId, active.getFirst().getBook().getId());
        assertEquals(RecommendationStrategy.PREFERENCE,
                active.getFirst().getStrategy());
        assertTrue(repository.findActiveByUserId(
                userId, now.plusDays(8), PageRequest.of(0, 1)
        ).isEmpty());

        jdbcTemplate.update(
                "UPDATE user_recommendations SET expires_at = ? WHERE user_id = ?",
                now.minusDays(1), userId
        );
        entityManager.clear();

        List<UserRecommendation> stored = repository.findStoredEligibleByUserId(
                userId, PageRequest.of(0, 1)
        );
        assertEquals(1, stored.size());
        assertEquals(bookId, stored.getFirst().getBook().getId());
        assertTrue(stored.getFirst().getExpiresAt().isBefore(now));

        jdbcTemplate.update("""
                INSERT INTO user_books (user_id, book_id, shelf_status, read_at)
                VALUES (?, ?, 'READ', ?)
                """, userId, bookId, now);
        entityManager.clear();

        assertTrue(repository.findStoredEligibleByUserId(
                userId, PageRequest.of(0, 1)
        ).isEmpty());

        List<UserRecommendation> beforeRead =
                repository.findEligibleBeforeRead(
                        userId, bookId, PageRequest.of(0, 1)
                );

        assertEquals(1, beforeRead.size());
        assertEquals(bookId, beforeRead.getFirst().getBook().getId());

        // 읽음 이벤트의 책이 아니라면 이미 읽은 추천은 그대로 제외
        assertTrue(repository.findEligibleBeforeRead(
                userId, 0L, PageRequest.of(0, 1)
        ).isEmpty());

        jdbcTemplate.update("""
        INSERT INTO reviews (
            user_id, book_id, title, content, rating, status, published_at
        )
        VALUES (?, ?, '추천 도서 리뷰', '테스트 리뷰 본문', 8, 'PUBLISHED', ?)
        """, userId, bookId, now);
        entityManager.clear();

        // 리뷰 발행과 읽음 처리가 함께 일어나도 해당 책을 확인 가능
        List<UserRecommendation> afterPublishing =
                repository.findEligibleBeforeRead(
                        userId, bookId, PageRequest.of(0, 1)
                );

        assertEquals(1, afterPublishing.size());
        assertEquals(bookId, afterPublishing.getFirst().getBook().getId());

        assertTrue(repository.findStoredEligibleByUserId(
                userId, PageRequest.of(0, 1)
        ).isEmpty());

        assertEquals(1, repository.deleteByUserId(userId));
        entityManager.flush();
        entityManager.clear();

        assertTrue(repository.findActiveByUserId(
                userId, now, PageRequest.of(0, 1)
        ).isEmpty());
    }
}
