package com.shiori.review.repository;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
class HashtagStatsRepositoryTest {

    private static final int CONCURRENT_REQUESTS = 20;

    private final HashtagStatsRepository
            hashtagStatsRepository;
    private final JdbcTemplate jdbcTemplate;

    private Long hashtagId;

    @Autowired
    HashtagStatsRepositoryTest(
            HashtagStatsRepository hashtagStatsRepository,
            JdbcTemplate jdbcTemplate
    ) {
        this.hashtagStatsRepository =
                hashtagStatsRepository;
        this.jdbcTemplate = jdbcTemplate;
    }

    @BeforeEach
    void setUp() {
        String name = "stats-" + UUID.randomUUID();

        hashtagId = jdbcTemplate.queryForObject(
                """
                INSERT INTO hashtags (name)
                VALUES (?)
                RETURNING id
                """,
                Long.class,
                name
        );
    }

    @AfterEach
    void cleanUp() {
        if (hashtagId != null) {
            jdbcTemplate.update(
                    "DELETE FROM hashtags WHERE id = ?",
                    hashtagId
            );
        }
    }

    @Test
    void incrementsUsageCountWithoutLostUpdates()
            throws Exception {
        ExecutorService executor =
                Executors.newFixedThreadPool(
                        CONCURRENT_REQUESTS
                );

        CountDownLatch ready =
                new CountDownLatch(CONCURRENT_REQUESTS);
        CountDownLatch start = new CountDownLatch(1);

        try {
            List<Future<Integer>> futures =
                    new ArrayList<>();

            for (int index = 0;
                 index < CONCURRENT_REQUESTS;
                 index++) {
                futures.add(
                        executor.submit(() -> {
                            ready.countDown();
                            start.await();

                            return hashtagStatsRepository
                                    .incrementUsageCounts(
                                            Set.of(hashtagId)
                                    );
                        })
                );
            }

            assertTrue(
                    ready.await(2, TimeUnit.SECONDS)
            );

            start.countDown();

            List<Integer> results = new ArrayList<>();

            for (Future<Integer> future : futures) {
                results.add(
                        future.get(10, TimeUnit.SECONDS)
                );
            }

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

            assertAll(
                    () -> assertTrue(
                            results.stream()
                                    .allMatch(
                                            updated ->
                                                    updated == 1
                                    )
                    ),
                    () -> assertEquals(
                            CONCURRENT_REQUESTS,
                            usageCount
                    )
            );
        } finally {
            executor.shutdownNow();
        }
    }

    @Test
    void decrementsUsageCountOnce()
            throws Exception {
        jdbcTemplate.update(
                """
                UPDATE hashtags
                SET usage_count = 1
                WHERE id = ?
                """,
                hashtagId
        );

        ExecutorService executor =
                Executors.newFixedThreadPool(2);

        CountDownLatch ready =
                new CountDownLatch(2);

        CountDownLatch start =
                new CountDownLatch(1);

        try {
            List<Future<Integer>> futures =
                    new ArrayList<>();

            for (int index = 0; index < 2; index++) {
                futures.add(
                        executor.submit(() -> {
                            ready.countDown();
                            start.await();

                            return hashtagStatsRepository
                                    .decrementUsageCounts(
                                            Set.of(hashtagId)
                                    );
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

            int updated = 0;

            int updatedCount = 0;

            for (Future<Integer> future : futures) {
                updatedCount += future.get(
                        10,
                        TimeUnit.SECONDS
                );
            }

            int totalUpdated = updatedCount;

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

            assertAll(
                    () -> assertEquals(
                            1,
                            totalUpdated
                    ),
                    () -> assertEquals(
                            0,
                            usageCount
                    )
            );
        } finally {
            executor.shutdownNow();
        }
    }
}