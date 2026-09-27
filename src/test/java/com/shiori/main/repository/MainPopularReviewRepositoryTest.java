package com.shiori.main.repository;

import com.shiori.review.entity.Review;
import com.shiori.review.entity.ReviewStatus;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.jdbc.core.JdbcTemplate;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class MainPopularReviewRepositoryTest {

    @Autowired
    private MainPopularReviewRepository repository;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void ranksRecentPublishedReviewsAndExcludesOthers() {
        OffsetDateTime now = OffsetDateTime.parse("2099-01-08T12:00:00Z");
        Long userId = insertUser();

        Long lower = insertReview(
                userId, "PUBLISHED", 4, 1, 0,
                now.minusDays(1), null
        ); // 4 + 2 = 6
        Long higher = insertReview(
                userId, "PUBLISHED", 1, 0, 2,
                now.minusDays(2), null
        ); // 1 + 6 = 7

        insertReview(userId, "PUBLISHED", 100, 0, 0,
                now.minusDays(8), null);
        insertReview(userId, "DRAFT", 100, 0, 0,
                null, null);
        insertReview(userId, "PUBLISHED", 100, 0, 0,
                now.minusDays(1), now);

        List<Long> result = repository.findTopCandidates(
                now.minusDays(7), now
        );

        assertEquals(List.of(higher, lower), result);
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
                "popular-" + suffix + "@example.com",
                "popular-" + suffix
        );
    }

    private Long insertReview(
            Long userId,
            String status,
            int likes,
            int bookmarks,
            int comments,
            OffsetDateTime publishedAt,
            OffsetDateTime deletedAt
    ) {
        Long bookId = jdbcTemplate.queryForObject(
                """
                INSERT INTO books (isbn, title, genre_id)
                VALUES (?, '인기 리뷰 테스트 도서',
                        (SELECT id FROM genres ORDER BY id LIMIT 1))
                RETURNING id
                """,
                Long.class,
                "popular-" + UUID.randomUUID().toString().substring(0, 12)
        );

        return jdbcTemplate.queryForObject(
                """
                INSERT INTO reviews
                    (user_id, book_id, title, content, rating, status,
                     like_count, bookmark_count, comment_count,
                     published_at, deleted_at)
                VALUES (?, ?, '테스트 리뷰', '본문', 8, ?, ?, ?, ?, ?, ?)
                RETURNING id
                """,
                Long.class,
                userId, bookId, status, likes, bookmarks, comments,
                publishedAt, deletedAt
        );
    }

    @Test
    void excludesReviewDeletedAfterCandidateSelection() {
        OffsetDateTime now = OffsetDateTime.parse("2099-01-08T12:00:00Z");
        Long userId = insertUser();
        Long deletedId = insertReview(
                userId, "PUBLISHED", 5, 0, 0, now.minusDays(1), null
        );
        Long visibleId = insertReview(
                userId, "PUBLISHED", 4, 0, 0, now.minusDays(1), null
        );

        List<Long> candidateIds = repository.findTopCandidates(
                now.minusDays(7), now
        );
        assertEquals(List.of(deletedId, visibleId), candidateIds);

        jdbcTemplate.update(
                "UPDATE reviews SET deleted_at = ? WHERE id = ?",
                now, deletedId
        );

        List<Long> visibleIds = repository
                .findByIdInAndStatusAndDeletedAtIsNull(
                        candidateIds, ReviewStatus.PUBLISHED
                )
                .stream()
                .map(Review::getId)
                .toList();

        assertEquals(List.of(visibleId), visibleIds);
    }
}