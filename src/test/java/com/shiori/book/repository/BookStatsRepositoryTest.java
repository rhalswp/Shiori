package com.shiori.book.repository;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
class BookStatsRepositoryTest {

    private static final int REQUESTS = 20;
    private static final short RATING = 8;

    private final BookStatsRepository repository;
    private final JdbcTemplate jdbcTemplate;

    private Long bookId;

    @Autowired
    BookStatsRepositoryTest(
            BookStatsRepository repository,
            JdbcTemplate jdbcTemplate
    ) {
        this.repository = repository;
        this.jdbcTemplate = jdbcTemplate;
    }

    @BeforeEach
    void setUp() {
        String isbn = "stats-"
                + UUID.randomUUID()
                .toString()
                .substring(0, 12);

        bookId = jdbcTemplate.queryForObject(
                """
                INSERT INTO books (
                    isbn,
                    title,
                    genre_id
                )
                SELECT ?, ?, id
                FROM genres
                ORDER BY display_order
                LIMIT 1
                RETURNING id
                """,
                Long.class,
                isbn,
                "집계 테스트 도서"
        );
    }

    @AfterEach
    void cleanUp() {
        if (bookId != null) {
            jdbcTemplate.update(
                    "DELETE FROM books WHERE id = ?",
                    bookId
            );
        }
    }

    @Test
    void incrementsReviewStats()
            throws Exception {
        List<Integer> results = runConcurrently(
                REQUESTS,
                () -> repository
                        .incrementPublishedReviewStats(
                                bookId,
                                RATING
                        )
        );

        int[] stats = findStats();

        assertAll(
                () -> assertTrue(
                        results.stream()
                                .allMatch(result -> result == 1)
                ),
                () -> assertEquals(
                        REQUESTS,
                        stats[0]
                ),
                () -> assertEquals(
                        REQUESTS,
                        stats[1]
                ),
                () -> assertEquals(
                        REQUESTS * RATING,
                        stats[2]
                )
        );
    }

    @Test
    void updatesRatingSum() {
        repository.incrementPublishedReviewStats(
                bookId,
                (short) 7
        );

        int updated =
                repository.updatePublishedReviewRating(
                        bookId,
                        2
                );

        int[] stats = findStats();

        assertAll(
                () -> assertEquals(1, updated),
                () -> assertEquals(
                        1,
                        stats[0]
                ),
                () -> assertEquals(
                        1,
                        stats[1]
                ),
                () -> assertEquals(
                        9,
                        stats[2]
                )
        );
    }

    @Test
    void decrementsReviewStatsOnce()
            throws Exception {
        repository.incrementPublishedReviewStats(
                bookId,
                RATING
        );

        List<Integer> results = runConcurrently(
                2,
                () -> repository
                        .decrementPublishedReviewStats(
                                bookId,
                                RATING
                        )
        );

        int[] stats = findStats();

        assertAll(
                () -> assertEquals(
                        1,
                        results.stream()
                                .mapToInt(Integer::intValue)
                                .sum()
                ),
                () -> assertEquals(
                        0,
                        stats[0]
                ),
                () -> assertEquals(
                        0,
                        stats[1]
                ),
                () -> assertEquals(
                        0,
                        stats[2]
                )
        );
    }

    @Test
    void incrementsWishCount()
            throws Exception {
        List<Integer> results = runConcurrently(
                REQUESTS,
                () -> repository.incrementWishCount(
                        bookId
                )
        );

        Integer wishCount =
                jdbcTemplate.queryForObject(
                        """
                        SELECT wish_count
                        FROM books
                        WHERE id = ?
                        """,
                        Integer.class,
                        bookId
                );

        assertAll(
                () -> assertTrue(
                        results.stream()
                                .allMatch(result ->
                                        result == 1
                                )
                ),
                () -> assertEquals(
                        REQUESTS,
                        wishCount
                )
        );
    }

    @Test
    void decrementsWishCountOnce()
            throws Exception {
        jdbcTemplate.update(
                """
                UPDATE books
                SET wish_count = 1
                WHERE id = ?
                """,
                bookId
        );

        List<Integer> results = runConcurrently(
                2,
                () -> repository
                        .decrementWishCountIfPositive(
                                bookId
                        )
        );

        Integer wishCount = jdbcTemplate.queryForObject(
                """
                SELECT wish_count
                FROM books
                WHERE id = ?
                """,
                Integer.class,
                bookId
        );

        assertAll(
                () -> assertEquals(
                        1,
                        results.stream()
                                .mapToInt(Integer::intValue)
                                .sum()
                ),
                () -> assertEquals(
                        0,
                        wishCount
                )
        );
    }

    @Test
    void incrementsViewCount() throws Exception {
        List<Integer> results = runConcurrently(
                REQUESTS,
                () -> repository.incrementViewCount(bookId)
        );

        Integer viewCount = jdbcTemplate.queryForObject(
                """
                SELECT view_count
                FROM books
                WHERE id = ?
                """,
                Integer.class,
                bookId
        );

        assertAll(
                () -> assertTrue(
                        results.stream()
                                .allMatch(result -> result == 1)
                ),
                () -> assertEquals(REQUESTS, viewCount)
        );
    }

    private int[] findStats() {
        return jdbcTemplate.queryForObject(
                """
                SELECT
                    review_count,
                    rating_count,
                    rating_sum
                FROM books
                WHERE id = ?
                """,
                (resultSet, rowNumber) ->
                        new int[]{
                                resultSet.getInt(
                                        "review_count"
                                ),
                                resultSet.getInt(
                                        "rating_count"
                                ),
                                resultSet.getInt(
                                        "rating_sum"
                                )
                        },
                bookId
        );
    }

    private List<Integer> runConcurrently(
            int requestCount,
            Callable<Integer> operation
    ) throws Exception {
        ExecutorService executor =
                Executors.newFixedThreadPool(
                        requestCount
                );

        CountDownLatch ready =
                new CountDownLatch(requestCount);

        CountDownLatch start =
                new CountDownLatch(1);

        try {
            List<Future<Integer>> futures =
                    new ArrayList<>();

            for (int index = 0;
                 index < requestCount;
                 index++) {
                futures.add(
                        executor.submit(() -> {
                            ready.countDown();
                            start.await();
                            return operation.call();
                        })
                );
            }

            assertTrue(
                    ready.await(
                            2,
                            TimeUnit.SECONDS
                    )
            );

            start.countDown();

            List<Integer> results =
                    new ArrayList<>();

            for (Future<Integer> future : futures) {
                results.add(
                        future.get(
                                10,
                                TimeUnit.SECONDS
                        )
                );
            }

            return results;
        } finally {
            executor.shutdownNow();
        }
    }
}