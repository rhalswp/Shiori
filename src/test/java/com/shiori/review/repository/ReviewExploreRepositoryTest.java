package com.shiori.review.repository;

import com.shiori.review.dto.request.ReviewExploreRequest;
import com.shiori.review.dto.request.ReviewExploreSort;
import com.shiori.review.entity.Review;
import com.shiori.review.entity.ReviewStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import(ReviewExploreRepository.class)
class ReviewExploreRepositoryTest {

    @Autowired
    private ReviewRepository reviewRepository;

    @Autowired
    private ReviewExploreRepository repository;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private Long bookId;

    private final OffsetDateTime publishedAt =
            OffsetDateTime.parse("2026-10-02T10:00:00+09:00");

    @BeforeEach
    void setUpBook() {
        bookId = jdbcTemplate.queryForObject(
                """
                INSERT INTO books (isbn, title, genre_id)
                VALUES (?, '탐색 테스트 도서',
                        (SELECT id FROM genres ORDER BY id LIMIT 1))
                RETURNING id
                """,
                Long.class,
                "exp-" + UUID.randomUUID().toString().substring(0, 12)
        );
    }

    @Test
    void ordersLatestByPublishedAtThenId() {
        Long older = insertReview(100, 100, publishedAt.minusDays(1));
        Long first = insertReview(0, 0, publishedAt);
        Long second = insertReview(0, 0, publishedAt);

        List<ReviewExploreRow> rows = repository.findCandidates(
                request(ReviewExploreSort.LATEST, 20),
                null
        );

        assertThat(rows)
                .extracting(ReviewExploreRow::reviewId)
                .containsExactly(second, first, older);
    }

    @Test
    void ordersPopularByLikesThenIdAndContinuesAfterCursor() {
        Long lower = insertReview(5, 100, publishedAt);
        Long first = insertReview(10, 0, publishedAt);
        Long second = insertReview(10, 0, publishedAt);

        ReviewExploreRequest request =
                request(ReviewExploreSort.POPULAR, 1);

        List<ReviewExploreRow> firstRows =
                repository.findCandidates(request, null);

        assertThat(firstRows)
                .extracting(ReviewExploreRow::reviewId)
                .containsExactly(second, first);

        List<ReviewExploreRow> nextRows = repository.findCandidates(
                request,
                firstRows.getFirst().toCursor(ReviewExploreSort.POPULAR)
        );

        assertThat(nextRows)
                .extracting(ReviewExploreRow::reviewId)
                .containsExactly(first, lower);
    }

    @Test
    void ordersViewByViewsThenId() {
        Long lower = insertReview(100, 5, publishedAt);
        Long first = insertReview(0, 10, publishedAt);
        Long second = insertReview(0, 10, publishedAt);

        List<ReviewExploreRow> rows = repository.findCandidates(
                request(ReviewExploreSort.VIEW, 20),
                null
        );

        assertThat(rows)
                .extracting(ReviewExploreRow::reviewId)
                .containsExactly(second, first, lower);
    }

    @Test
    void excludesDraftDeletedReviewAndDeletedAuthor() {
        Long visible = insertReview(0, 0, publishedAt);
        Long draft = insertReview(100, 100, publishedAt);
        Long deleted = insertReview(100, 100, publishedAt);
        Long deletedAuthorReview = insertReview(100, 100, publishedAt);

        jdbcTemplate.update(
                "UPDATE reviews SET status = 'DRAFT' WHERE id = ?",
                draft
        );

        jdbcTemplate.update(
                "UPDATE reviews SET deleted_at = now() WHERE id = ?",
                deleted
        );

        jdbcTemplate.update(
                """
                UPDATE users SET deleted_at = now()
                WHERE id = (SELECT user_id FROM reviews WHERE id = ?)
                """,
                deletedAuthorReview
        );

        List<ReviewExploreRow> rows = repository.findCandidates(
                request(ReviewExploreSort.LATEST, 20),
                null
        );

        assertThat(rows)
                .extracting(ReviewExploreRow::reviewId)
                .containsExactly(visible);
    }

    private ReviewExploreRequest request(
            ReviewExploreSort sort,
            int size
    ) {
        return new ReviewExploreRequest(
                bookId,
                null,
                null,
                null,
                null,
                size,
                sort.name()
        );
    }

    private Long insertReview(
            int likes,
            int views,
            OffsetDateTime time
    ) {
        String suffix = UUID.randomUUID().toString().substring(0, 8);

        Long userId = jdbcTemplate.queryForObject(
                """
                INSERT INTO users (email, password, nickname, birth_year)
                VALUES (?, 'encoded-password', ?, 2000)
                RETURNING id
                """,
                Long.class,
                "explore-" + suffix + "@example.com",
                "explore-" + suffix
        );

        return jdbcTemplate.queryForObject(
                """
                INSERT INTO reviews (
                    user_id, book_id, title, content, rating, status,
                    like_count, view_count, published_at
                )
                VALUES (?, ?, '탐색 리뷰', '테스트 본문', 8,
                        'PUBLISHED', ?, ?, ?)
                RETURNING id
                """,
                Long.class,
                userId,
                bookId,
                likes,
                views,
                time
        );
    }

    @Test
    void combinesGenreAndEmotionFiltersWithoutDuplicateReviews() {
        Long genreId = jdbcTemplate.queryForObject(
                "SELECT genre_id FROM books WHERE id = ?",
                Long.class,
                bookId
        );

        List<Long> emotionIds = jdbcTemplate.queryForList(
                "SELECT id FROM emotions ORDER BY id LIMIT 3",
                Long.class
        );

        Long matching = insertReview(0, 0, publishedAt);
        Long otherEmotion = insertReview(0, 0, publishedAt);
        Long otherGenre = insertReview(0, 0, publishedAt);

        linkEmotion(matching, emotionIds.get(0));
        linkEmotion(matching, emotionIds.get(1));
        linkEmotion(otherEmotion, emotionIds.get(2));
        linkEmotion(otherGenre, emotionIds.get(0));

        Long otherGenreId = jdbcTemplate.queryForObject(
                "SELECT id FROM genres WHERE id <> ? ORDER BY id LIMIT 1",
                Long.class,
                genreId
        );

        Long otherBookId = jdbcTemplate.queryForObject(
                """
                INSERT INTO books (isbn, title, genre_id)
                VALUES (?, '다른 장르 도서', ?)
                RETURNING id
                """,
                Long.class,
                "exp-" + UUID.randomUUID().toString().substring(0, 12),
                otherGenreId
        );

        jdbcTemplate.update(
                "UPDATE reviews SET book_id = ? WHERE id = ?",
                otherBookId,
                otherGenre
        );

        ReviewExploreRequest request = new ReviewExploreRequest(
                null,
                List.of(genreId),
                List.of(emotionIds.get(0), emotionIds.get(1)),
                null,
                null,
                20,
                "LATEST"
        );

        assertThat(repository.findCandidates(request, null))
                .extracting(ReviewExploreRow::reviewId)
                .containsExactly(matching);
    }

    @Test
    void acceptsAnySelectedGenreWithinGenreFilter() {
        List<Long> genreIds = jdbcTemplate.queryForList(
                "SELECT id FROM genres ORDER BY id LIMIT 2",
                Long.class
        );

        Long first = insertReview(0, 0, publishedAt);
        Long second = insertReview(0, 0, publishedAt);

        Long secondBookId = jdbcTemplate.queryForObject(
                """
                INSERT INTO books (isbn, title, genre_id)
                VALUES (?, '두 번째 장르 도서', ?)
                RETURNING id
                """,
                Long.class,
                "exp-" + UUID.randomUUID().toString().substring(0, 12),
                genreIds.get(1)
        );

        jdbcTemplate.update(
                "UPDATE reviews SET book_id = ? WHERE id = ?",
                secondBookId,
                second
        );

        ReviewExploreRequest request = new ReviewExploreRequest(
                null,
                genreIds,
                null,
                null,
                null,
                20,
                "LATEST"
        );

        Set<Long> expectedIds = Set.of(first, second);

        assertThat(repository.findCandidates(request, null)
                .stream()
                .map(ReviewExploreRow::reviewId)
                .filter(expectedIds::contains)
                .toList())
                .containsExactly(second, first);
    }

    @Test
    void filtersByExactHashtagName() {
        Long matching = insertReview(0, 0, publishedAt);
        insertReview(0, 0, publishedAt);

        String hashtagName = "탐색-" + UUID.randomUUID();

        Long hashtagId = jdbcTemplate.queryForObject(
                """
                INSERT INTO hashtags (name)
                VALUES (?)
                RETURNING id
                """,
                Long.class,
                hashtagName
        );

        jdbcTemplate.update(
                """
                INSERT INTO review_hashtags (review_id, hashtag_id)
                VALUES (?, ?)
                """,
                matching,
                hashtagId
        );

        ReviewExploreRequest request = new ReviewExploreRequest(
                bookId,
                null,
                null,
                hashtagName,
                null,
                20,
                "LATEST"
        );

        assertThat(repository.findCandidates(request, null))
                .extracting(ReviewExploreRow::reviewId)
                .containsExactly(matching);
    }

    @Test
    void treatsEmptyFilterListsAsNoFilter() {
        Long matching = insertReview(0, 0, publishedAt);

        ReviewExploreRequest request = new ReviewExploreRequest(
                bookId,
                List.of(),
                List.of(),
                null,
                null,
                20,
                "LATEST"
        );

        assertThat(repository.findCandidates(request, null))
                .extracting(ReviewExploreRow::reviewId)
                .containsExactly(matching);
    }

    private void linkEmotion(Long reviewId, Long emotionId) {
        jdbcTemplate.update(
                """
                INSERT INTO review_emotions (review_id, emotion_id)
                VALUES (?, ?)
                """,
                reviewId,
                emotionId
        );
    }

    @Test
    void excludesReviewsMadeInvisibleAfterCandidateSelection() {
        Long visible = insertReview(0, 0, publishedAt);
        Long deleted = insertReview(0, 0, publishedAt);
        Long draft = insertReview(0, 0, publishedAt);
        Long deletedAuthorReview = insertReview(0, 0, publishedAt);

        List<Long> candidateIds = repository.findCandidates(
                        request(ReviewExploreSort.LATEST, 20),
                        null
                )
                .stream()
                .map(ReviewExploreRow::reviewId)
                .toList();

        assertThat(candidateIds)
                .containsExactlyInAnyOrder(
                        visible,
                        deleted,
                        draft,
                        deletedAuthorReview
                );

        jdbcTemplate.update(
                "UPDATE reviews SET deleted_at = now() WHERE id = ?",
                deleted
        );

        jdbcTemplate.update(
                "UPDATE reviews SET status = 'DRAFT' WHERE id = ?",
                draft
        );

        jdbcTemplate.update(
                """
                UPDATE users SET deleted_at = now()
                WHERE id = (SELECT user_id FROM reviews WHERE id = ?)
                """,
                deletedAuthorReview
        );

        List<Review> result = reviewRepository.findVisibleWithDetailsByIdIn(
                candidateIds,
                ReviewStatus.PUBLISHED
        );

        assertThat(result)
                .extracting(Review::getId)
                .containsExactly(visible);
    }
}