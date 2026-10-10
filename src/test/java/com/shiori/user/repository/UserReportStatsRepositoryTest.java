package com.shiori.user.repository;

import com.shiori.review.entity.ReviewStatus;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.data.domain.PageRequest;
import org.springframework.jdbc.core.JdbcTemplate;

import java.time.OffsetDateTime;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class UserReportStatsRepositoryTest {

    @Autowired private UserReportStatsRepository repository;
    @Autowired private JdbcTemplate jdbc;

    @Test
    void excludesDraftDeletedAndOtherAuthorsFromReviewStatistics() {
        Long user = insertUser();
        Long other = insertUser();
        Long genre = jdbc.queryForObject("SELECT id FROM genres ORDER BY id LIMIT 1", Long.class);
        Long book = insertBook(genre);
        Long published = insertReview(user, book, "PUBLISHED", false, "2026-09-01T12:00:00+09:00");
        insertReview(user, book, "DRAFT", false, "2026-09-01T12:00:00+09:00");
        insertReview(user, book, "PUBLISHED", true, "2026-09-01T12:00:00+09:00");
        insertReview(other, book, "PUBLISHED", false, "2026-09-01T12:00:00+09:00");
        Long emotion = jdbc.queryForObject("SELECT id FROM emotions ORDER BY id LIMIT 1", Long.class);
        jdbc.update("INSERT INTO review_emotions(review_id,emotion_id) VALUES (?,?)", published, emotion);
        assertThat(repository.findPublishedReviewIds(user, ReviewStatus.PUBLISHED)).containsExactly(published);
        var emotions = repository.findEmotionGroups(user, ReviewStatus.PUBLISHED);
        assertThat(emotions).hasSize(1);
        assertThat(emotions.getFirst().getCount()).isEqualTo(1);
        var genres = repository.findGenreGroups(user, ReviewStatus.PUBLISHED);
        assertThat(genres).hasSize(1);
        assertThat(genres.getFirst().getId()).isEqualTo(genre);
        assertThat(genres.getFirst().getCount()).isEqualTo(1);
    }

    @Test
    void groupsReadsUsingKoreanMonthBoundaryAndExcludesWishes() {
        Long user = insertUser();
        Long genre = jdbc.queryForObject("SELECT id FROM genres ORDER BY id LIMIT 1", Long.class);
        Long before = insertBook(genre);
        Long after = insertBook(genre);
        Long wish = insertBook(genre);
        jdbc.update("INSERT INTO user_books(user_id,book_id,shelf_status,read_at) VALUES (?,?,'READ',?::timestamptz)",
                user, before, "2026-09-30T14:59:59Z");
        jdbc.update("INSERT INTO user_books(user_id,book_id,shelf_status,read_at) VALUES (?,?,'READ',?::timestamptz)",
                user, after, "2026-09-30T15:00:00Z");
        jdbc.update("INSERT INTO user_books(user_id,book_id,shelf_status) VALUES (?,?,'WISH')", user, wish);
        var rows = repository.findMonthlyReads(user, OffsetDateTime.parse("2026-09-01T00:00:00+09:00"),
                OffsetDateTime.parse("2026-11-01T00:00:00+09:00"));
        assertThat(rows).hasSize(2);
        assertThat(rows.getFirst().getMonth()).isEqualTo("2026-09");
        assertThat(rows.getLast().getMonth()).isEqualTo("2026-10");
        assertThat(rows).allSatisfy(row -> assertThat(row.getCount()).isEqualTo(1));
    }

    @Test
    void limitsRecentHashtagsAndBreaksTiesById() {
        Long user = insertUser();
        Long genre = jdbc.queryForObject("SELECT id FROM genres ORDER BY id LIMIT 1", Long.class);
        Long published = insertReview(user, insertBook(genre), "PUBLISHED", false, "2026-09-01T12:00:00+09:00");
        Long old = insertReview(user, insertBook(genre), "PUBLISHED", false, "2026-01-01T12:00:00+09:00");
        Long first = insertTag();
        Long second = insertTag();
        for (Long tag : java.util.List.of(first, second)) {
            jdbc.update("INSERT INTO review_hashtags(review_id,hashtag_id) VALUES (?,?)", published, tag);
            jdbc.update("INSERT INTO review_hashtags(review_id,hashtag_id) VALUES (?,?)", old, tag);
        }
        var rows = repository.findRecentKeywords(user, ReviewStatus.PUBLISHED,
                OffsetDateTime.parse("2026-07-10T00:00:00+09:00"),
                OffsetDateTime.parse("2026-10-10T00:00:00+09:00"), PageRequest.of(0, 1));
        assertThat(rows).hasSize(1);
        assertThat(rows.getFirst().getId()).isEqualTo(first);
        assertThat(rows.getFirst().getCount()).isEqualTo(1);
    }

    private Long insertUser() {
        String unique = UUID.randomUUID().toString().substring(0, 12);
        return jdbc.queryForObject("""
                INSERT INTO users(email,password,nickname,birth_year,gender)
                VALUES (?,'hash',?,2000,'NONE') RETURNING id
                """, Long.class, unique + "@example.test", "u" + unique);
    }

    private Long insertBook(Long genre) {
        return jdbc.queryForObject("INSERT INTO books(isbn,title,genre_id) VALUES (?,'개인 리포트 테스트',?) RETURNING id",
                Long.class, "urp-" + UUID.randomUUID().toString().substring(0, 12), genre);
    }

    private Long insertReview(Long user, Long book, String status, boolean deleted, String publishedAt) {
        return jdbc.queryForObject("""
                INSERT INTO reviews(user_id,book_id,title,content,rating,status,published_at,deleted_at)
                VALUES (?,?,'제목','본문',8,?,?::timestamptz,CASE WHEN ? THEN now() ELSE NULL END) RETURNING id
                """, Long.class, user, book, status, publishedAt, deleted);
    }

    private Long insertTag() {
        return jdbc.queryForObject("INSERT INTO hashtags(name) VALUES (?) RETURNING id", Long.class,
                "urp-" + UUID.randomUUID().toString().substring(0, 12));
    }
}
