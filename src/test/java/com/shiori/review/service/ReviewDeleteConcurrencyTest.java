package com.shiori.review.service;

import com.shiori.book.entity.Book;
import com.shiori.book.repository.BookRepository;
import com.shiori.book.repository.BookStatsRepository;
import com.shiori.book.service.BookEmotionStatsService;
import com.shiori.emotion.entity.Emotion;
import com.shiori.emotion.repository.EmotionRepository;
import com.shiori.genre.repository.GenreRepository;
import com.shiori.global.exception.BusinessException;
import com.shiori.global.exception.ErrorCode;
import com.shiori.review.entity.Hashtag;
import com.shiori.review.entity.Review;
import com.shiori.review.repository.HashtagRepository;
import com.shiori.review.repository.HashtagStatsRepository;
import com.shiori.review.repository.ReviewRepository;
import com.shiori.user.entity.Gender;
import com.shiori.user.entity.User;
import com.shiori.user.repository.UserRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

@SpringBootTest
class ReviewDeleteConcurrencyTest {

    private final ReviewDeleteService deleteService;
    private final ReviewRepository reviewRepository;
    private final UserRepository userRepository;
    private final BookRepository bookRepository;
    private final GenreRepository genreRepository;
    private final EmotionRepository emotionRepository;
    private final HashtagRepository hashtagRepository;
    private final BookStatsRepository bookStatsRepository;
    private final HashtagStatsRepository hashtagStatsRepository;
    private final BookEmotionStatsService emotionStatsService;
    private final JdbcTemplate jdbcTemplate;

    private Long userId;
    private Long bookId;
    private Long reviewId;
    private Long hashtagId;
    private Long emotionId;

    @Autowired
    ReviewDeleteConcurrencyTest(
            ReviewDeleteService deleteService,
            ReviewRepository reviewRepository,
            UserRepository userRepository,
            BookRepository bookRepository,
            GenreRepository genreRepository,
            EmotionRepository emotionRepository,
            HashtagRepository hashtagRepository,
            BookStatsRepository bookStatsRepository,
            HashtagStatsRepository hashtagStatsRepository,
            BookEmotionStatsService emotionStatsService,
            JdbcTemplate jdbcTemplate
    ) {
        this.deleteService = deleteService;
        this.reviewRepository = reviewRepository;
        this.userRepository = userRepository;
        this.bookRepository = bookRepository;
        this.genreRepository = genreRepository;
        this.emotionRepository = emotionRepository;
        this.hashtagRepository = hashtagRepository;
        this.bookStatsRepository = bookStatsRepository;
        this.hashtagStatsRepository = hashtagStatsRepository;
        this.emotionStatsService = emotionStatsService;
        this.jdbcTemplate = jdbcTemplate;
    }

    @BeforeEach
    void setUp() {
        String suffix = UUID.randomUUID()
                .toString()
                .substring(0, 8);

        User user = userRepository.saveAndFlush(
                User.createLocal(
                        "delete-" + suffix + "@example.com",
                        "encoded-password",
                        "delete-" + suffix,
                        (short) 2000,
                        Gender.NONE,
                        5
                )
        );

        Book book = bookRepository.saveAndFlush(
                Book.create(
                        "978" + suffix,
                        "삭제 테스트 도서",
                        "작가",
                        null,
                        null,
                        null,
                        null,
                        genreRepository
                                .findAll()
                                .getFirst()
                )
        );

        Emotion emotion = emotionRepository
                .findAllByOrderByDisplayOrderAsc()
                .getFirst();

        Hashtag hashtag = hashtagRepository.saveAndFlush(
                Hashtag.create(
                        "삭제-" + suffix
                )
        );

        Review review = Review.draft(user);

        review.writeDraft(
                book,
                "삭제할 리뷰",
                "본문",
                (short) 8,
                Set.of(emotion),
                Set.of(hashtag),
                null
        );

        review.publish(
                OffsetDateTime.now(ZoneOffset.UTC)
        );

        review = reviewRepository.saveAndFlush(review);

        bookStatsRepository
                .incrementPublishedReviewStats(
                        book.getId(),
                        (short) 8
                );

        hashtagStatsRepository
                .incrementUsageCounts(
                        Set.of(hashtag.getId())
                );

        emotionStatsService.refresh(book);

        userId = user.getId();
        bookId = book.getId();
        reviewId = review.getId();
        hashtagId = hashtag.getId();
        emotionId = emotion.getId();
    }

    @AfterEach
    void cleanUp() {
        if (reviewId != null) {
            jdbcTemplate.update(
                    """
                    DELETE FROM review_emotions
                    WHERE review_id = ?
                    """,
                    reviewId
            );

            jdbcTemplate.update(
                    """
                    DELETE FROM review_hashtags
                    WHERE review_id = ?
                    """,
                    reviewId
            );

            jdbcTemplate.update(
                    """
                    DELETE FROM reviews
                    WHERE id = ?
                    """,
                    reviewId
            );
        }

        if (bookId != null) {
            jdbcTemplate.update(
                    """
                    DELETE FROM book_emotions
                    WHERE book_id = ?
                    """,
                    bookId
            );

            jdbcTemplate.update(
                    """
                    DELETE FROM books
                    WHERE id = ?
                    """,
                    bookId
            );
        }

        if (hashtagId != null) {
            jdbcTemplate.update(
                    """
                    DELETE FROM hashtags
                    WHERE id = ?
                    """,
                    hashtagId
            );
        }

        if (userId != null) {
            jdbcTemplate.update(
                    """
                    DELETE FROM users
                    WHERE id = ?
                    """,
                    userId
            );
        }
    }

    @Test
    void deletesPublishedReviewOnce()
            throws Exception {
        ExecutorService executor =
                Executors.newFixedThreadPool(2);

        CountDownLatch ready =
                new CountDownLatch(2);

        CountDownLatch start =
                new CountDownLatch(1);

        try {
            List<Future<ErrorCode>> futures =
                    new ArrayList<>();

            for (int index = 0; index < 2; index++) {
                futures.add(
                        executor.submit(() -> {
                            ready.countDown();
                            start.await();

                            try {
                                deleteService.delete(
                                        userId,
                                        reviewId
                                );
                                return null;
                            } catch (
                                    BusinessException exception
                            ) {
                                return exception.getErrorCode();
                            }
                        })
                );
            }

            assertEquals(
                    true,
                    ready.await(
                            2,
                            TimeUnit.SECONDS
                    )
            );

            start.countDown();

            List<ErrorCode> results =
                    new ArrayList<>();

            for (Future<ErrorCode> future : futures) {
                results.add(
                        future.get(
                                10,
                                TimeUnit.SECONDS
                        )
                );
            }

            verifyResults(results);
            verifyDatabase();
        } finally {
            executor.shutdownNow();
        }
    }

    private void verifyResults(
            List<ErrorCode> results
    ) {
        long successCount = results.stream()
                .filter(Objects::isNull)
                .count();

        long deletedCount = results.stream()
                .filter(
                        code ->
                                code == ErrorCode.RESOURCE_DELETED
                )
                .count();

        assertAll(
                () -> assertEquals(
                        1L,
                        successCount
                ),
                () -> assertEquals(
                        1L,
                        deletedCount
                )
        );
    }

    private void verifyDatabase() {
        OffsetDateTime deletedAt =
                jdbcTemplate.queryForObject(
                        """
                        SELECT deleted_at
                        FROM reviews
                        WHERE id = ?
                        """,
                        OffsetDateTime.class,
                        reviewId
                );

        Integer reviewCount =
                jdbcTemplate.queryForObject(
                        """
                        SELECT review_count
                        FROM books
                        WHERE id = ?
                        """,
                        Integer.class,
                        bookId
                );

        Integer ratingCount =
                jdbcTemplate.queryForObject(
                        """
                        SELECT rating_count
                        FROM books
                        WHERE id = ?
                        """,
                        Integer.class,
                        bookId
                );

        Integer ratingSum =
                jdbcTemplate.queryForObject(
                        """
                        SELECT rating_sum
                        FROM books
                        WHERE id = ?
                        """,
                        Integer.class,
                        bookId
                );

        Integer usageCount =
                jdbcTemplate.queryForObject(
                        """
                        SELECT usage_count
                        FROM hashtags
                        WHERE id = ?
                        """,
                        Integer.class,
                        hashtagId
                );

        BigDecimal reviewRatio =
                jdbcTemplate.queryForObject(
                        """
                        SELECT review_ratio
                        FROM book_emotions
                        WHERE book_id = ?
                          AND emotion_id = ?
                        """,
                        BigDecimal.class,
                        bookId,
                        emotionId
                );

        Integer reviewSample =
                jdbcTemplate.queryForObject(
                        """
                        SELECT review_sample
                        FROM book_emotions
                        WHERE book_id = ?
                          AND emotion_id = ?
                        """,
                        Integer.class,
                        bookId,
                        emotionId
                );

        assertAll(
                () -> assertNotNull(deletedAt),
                () -> assertEquals(0, reviewCount),
                () -> assertEquals(0, ratingCount),
                () -> assertEquals(0, ratingSum),
                () -> assertEquals(0, usageCount),
                () -> assertEquals(
                        new BigDecimal("0.000"),
                        reviewRatio
                ),
                () -> assertEquals(0, reviewSample)
        );
    }
}