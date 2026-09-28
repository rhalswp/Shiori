package com.shiori.main.repository;

import com.shiori.review.entity.Review;
import com.shiori.review.entity.ReviewStatus;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.data.domain.PageRequest;
import org.springframework.jdbc.core.JdbcTemplate;

import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class MainCurationRepositoryTest {

    @Autowired
    private MainCurationRepository repository;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void returnsLatestPublishedUndeletedReviewsByGenre() {
        Long userId = insertUser();
        Long targetGenreId = genreId(9);
        Long otherGenreId = genreId(8);
        OffsetDateTime now = OffsetDateTime.parse("2099-01-08T12:00:00Z");

        Long older = insertReview(
                userId, insertBook(targetGenreId),
                "PUBLISHED", now.minusDays(1), null
        );
        Long newer = insertReview(
                userId, insertBook(targetGenreId),
                "PUBLISHED", now, null
        );
        insertReview(
                userId, insertBook(targetGenreId),
                "PUBLISHED", now.plusDays(1), now.plusDays(1)
        );
        insertReview(
                userId, insertBook(targetGenreId),
                "DRAFT", null, null
        );
        insertReview(
                userId, insertBook(otherGenreId),
                "PUBLISHED", now.plusDays(1), null
        );

        List<Long> ids = repository.findLatestByGenre(
                targetGenreId,
                ReviewStatus.PUBLISHED,
                PageRequest.of(0, 10)
        ).stream().map(Review::getId).toList();

        assertEquals(List.of(newer, older), ids);
    }

    @Test
    void returnsAtMostTenLatestReviewsByEmotion() {
        Long userId = insertUser();
        Long genreId = genreId(9);
        OffsetDateTime now = OffsetDateTime.parse("2099-01-08T12:00:00Z");

        Long emotionId = jdbcTemplate.queryForObject(
                """
                INSERT INTO emotions (name, display_order)
                VALUES (?, 999)
                RETURNING id
                """,
                Long.class,
                "curation-" + UUID.randomUUID().toString().substring(0, 12)
        );
        Long otherEmotionId = jdbcTemplate.queryForObject(
                "SELECT id FROM emotions ORDER BY id LIMIT 1",
                Long.class
        );

        List<Long> expectedOrder = new ArrayList<>();
        for (int i = 0; i < 11; i++) {
            Long reviewId = insertReview(
                    userId, insertBook(genreId),
                    "PUBLISHED", now.minusMinutes(i), null
            );
            jdbcTemplate.update(
                    "INSERT INTO review_emotions (review_id, emotion_id) VALUES (?, ?)",
                    reviewId, emotionId
            );
            expectedOrder.add(reviewId);
        }

        Long otherEmotionReview = insertReview(
                userId, insertBook(genreId),
                "PUBLISHED", now.plusDays(1), null
        );
        jdbcTemplate.update(
                "INSERT INTO review_emotions (review_id, emotion_id) VALUES (?, ?)",
                otherEmotionReview, otherEmotionId
        );

        List<Long> ids = repository.findLatestByEmotion(
                emotionId,
                ReviewStatus.PUBLISHED,
                PageRequest.of(0, 10)
        ).stream().map(Review::getId).toList();

        assertEquals(expectedOrder.subList(0, 10), ids);
    }

    private Long genreId(int code) {
        return jdbcTemplate.queryForObject(
                "SELECT id FROM genres WHERE code = ?",
                Long.class,
                code
        );
    }

    private Long insertUser() {
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        return jdbcTemplate.queryForObject(
                """
                INSERT INTO users (email, password, nickname, birth_year)
                VALUES (?, 'encoded-password', ?, 2000)
                RETURNING id
                """,
                Long.class,
                "curation-" + suffix + "@example.com",
                "curation-" + suffix
        );
    }

    private Long insertBook(Long genreId) {
        return jdbcTemplate.queryForObject(
                """
                INSERT INTO books (isbn, title, genre_id)
                VALUES (?, '큐레이션 테스트 도서', ?)
                RETURNING id
                """,
                Long.class,
                "curation-" + UUID.randomUUID().toString().substring(0, 11),
                genreId
        );
    }

    private Long insertReview(
            Long userId,
            Long bookId,
            String status,
            OffsetDateTime publishedAt,
            OffsetDateTime deletedAt
    ) {
        return jdbcTemplate.queryForObject(
                """
                INSERT INTO reviews
                    (user_id, book_id, title, content, rating,
                     status, published_at, deleted_at)
                VALUES (?, ?, '큐레이션 테스트 리뷰', '본문', 8, ?, ?, ?)
                RETURNING id
                """,
                Long.class,
                userId, bookId, status, publishedAt, deletedAt
        );
    }
}