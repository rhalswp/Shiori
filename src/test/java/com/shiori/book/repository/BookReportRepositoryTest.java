package com.shiori.book.repository;

import com.shiori.book.entity.ShelfStatus;
import com.shiori.review.entity.ReviewStatus;
import com.shiori.user.entity.UserRole;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.data.domain.PageRequest;
import org.springframework.jdbc.core.JdbcTemplate;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class BookReportRepositoryTest {

    @Autowired private BookReportRepository repository;
    @Autowired private JdbcTemplate jdbc;

    @Test
    void countsOnlyReadUsersAndSeparatelyIdentifiesAiReviews() {
        Long book = insertBook();
        Long user = insertUser("USER");
        Long ai = insertUser("AI");
        jdbc.update("INSERT INTO user_books (user_id,book_id,shelf_status,read_at) VALUES (?,?,'READ',now())",
                user, book);
        jdbc.update("INSERT INTO user_books (user_id,book_id,shelf_status,read_at) VALUES (?,?,'READ',now())",
                ai, book);
        insertReview(book, user, 8, 3, "PUBLISHED", false);
        insertReview(book, ai, 10, 4, "PUBLISHED", false);
        insertReview(book, user, 1, 100, "DRAFT", false);
        insertReview(book, user, 1, 100, "PUBLISHED", true);

        var readers = repository.findReaderGroups(book, ShelfStatus.READ, UserRole.AI);
        assertThat(readers).hasSize(1);
        assertThat(readers.getFirst().getReaderCount()).isEqualTo(1);
        var aggregate = repository.findReviewAggregate(book, ReviewStatus.PUBLISHED, UserRole.AI);
        assertThat(aggregate.getReviewCount()).isEqualTo(2);
        assertThat(aggregate.getRatingCount()).isEqualTo(2);
        assertThat(aggregate.getRatingSum()).isEqualTo(18);
        assertThat(aggregate.getLikeCount()).isEqualTo(7);
        assertThat(aggregate.getAiReviewCount()).isEqualTo(1);
        assertThat(repository.findRatingGroups(book, ReviewStatus.PUBLISHED)).hasSize(2);
    }

    @Test
    void countsTagsOnlyForPublishedUndeletedReviews() {
        Long book = insertBook();
        Long user = insertUser("USER");
        Long published = insertReview(book, user, 8, 0, "PUBLISHED", false);
        Long deleted = insertReview(book, user, 1, 0, "PUBLISHED", true);
        Long tag = jdbc.queryForObject(
                "INSERT INTO hashtags(name) VALUES (?) RETURNING id", Long.class,
                "report-" + UUID.randomUUID().toString().substring(0, 8));
        jdbc.update("INSERT INTO review_hashtags(review_id,hashtag_id) VALUES (?,?)", published, tag);
        jdbc.update("INSERT INTO review_hashtags(review_id,hashtag_id) VALUES (?,?)", deleted, tag);
        var tags = repository.findTopHashtags(book, ReviewStatus.PUBLISHED, PageRequest.of(0, 5));
        assertThat(tags).hasSize(1);
        assertThat(tags.getFirst().getReviewCount()).isEqualTo(1);
    }

    @Test
    void returnsZeroCountsWithoutInventingReviews() {
        Long book = insertBook();
        var aggregate = repository.findReviewAggregate(book, ReviewStatus.PUBLISHED, UserRole.AI);
        assertThat(aggregate.getReviewCount()).isZero();
        assertThat(aggregate.getRatingCount()).isZero();
        assertThat(aggregate.getLikeCount()).isZero();
    }

    private Long insertBook() {
        Long genre = jdbc.queryForObject("SELECT id FROM genres ORDER BY id LIMIT 1", Long.class);
        return jdbc.queryForObject(
                "INSERT INTO books(isbn,title,genre_id) VALUES (?,'리포트 테스트',?) RETURNING id",
                Long.class, "report-" + UUID.randomUUID().toString().substring(0, 12), genre);
    }

    private Long insertUser(String role) {
        String unique = UUID.randomUUID().toString().substring(0, 12);
        return jdbc.queryForObject("""
                INSERT INTO users(email,password,nickname,birth_year,gender,role)
                VALUES (?, 'test-hash', ?, 2000, 'FEMALE', ?) RETURNING id
                """, Long.class, unique + "@example.test", "r" + unique, role);
    }

    private Long insertReview(Long book, Long user, int rating, int likes, String status, boolean deleted) {
        return jdbc.queryForObject("""
                INSERT INTO reviews(book_id,user_id,title,content,rating,like_count,status,published_at,deleted_at)
                VALUES (?,?,'제목','본문',?,?,?,now(),CASE WHEN ? THEN now() ELSE NULL END)
                RETURNING id
                """, Long.class, book, user, rating, likes, status, deleted);
    }
}
