package com.shiori.ai.repository;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.data.redis.connection.RedisStandaloneConfiguration;
import org.springframework.data.redis.connection.lettuce.LettuceClientConfiguration;
import org.springframework.data.redis.connection.lettuce.LettuceConnectionFactory;
import org.springframework.data.redis.core.StringRedisTemplate;

import java.time.Duration;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;

@EnabledIfEnvironmentVariable(
        named = "RUN_REDIS_INTEGRATION_TESTS",
        matches = "true"
)
class GeminiQuotaRepositoryIntegrationTest {

    private static final LocalDate QUOTA_DATE =
            LocalDate.of(2026, 10, 9);
    private static final Duration UNTIL_RESET =
            Duration.ofMinutes(2);

    private LettuceConnectionFactory connectionFactory;
    private StringRedisTemplate redisTemplate;
    private GeminiQuotaRepository repository;
    private String model;

    @BeforeEach
    void setUp() {
        model = "quota-test-" + UUID.randomUUID();

        String host = System.getenv()
                .getOrDefault("REDIS_HOST", "localhost");
        int port = Integer.parseInt(
                System.getenv().getOrDefault("REDIS_PORT", "6379")
        );

        var configuration = new RedisStandaloneConfiguration(host, port);
        var clientConfiguration = LettuceClientConfiguration.builder()
                .commandTimeout(Duration.ofSeconds(5))
                .shutdownTimeout(Duration.ofMillis(100))
                .build();

        connectionFactory = new LettuceConnectionFactory(
                configuration,
                clientConfiguration
        );
        connectionFactory.afterPropertiesSet();
        connectionFactory.start();

        redisTemplate = new StringRedisTemplate(connectionFactory);
        repository = new GeminiQuotaRepository(redisTemplate);
    }

    @AfterEach
    void tearDown() {
        try {
            if (redisTemplate != null && model != null) {
                // 이번 테스트가 만든 정확한 키만 삭제
                redisTemplate.delete(List.of(
                        minuteKey(),
                        dayKey(QUOTA_DATE),
                        dayKey(QUOTA_DATE.plusDays(1))
                ));
            }
        } finally {
            if (connectionFactory != null) {
                connectionFactory.destroy();
            }
        }
    }

    @Test
    void enforcesMinuteLimitWithoutCountingRejectedRequest() {
        assertThat(acquire(QUOTA_DATE, 2, 100)).isTrue();
        assertThat(acquire(QUOTA_DATE, 2, 100)).isTrue();
        assertThat(acquire(QUOTA_DATE, 2, 100)).isFalse();

        assertThat(redisTemplate.opsForZSet().zCard(minuteKey()))
                .isEqualTo(2L);
        assertThat(redisTemplate.opsForValue().get(dayKey(QUOTA_DATE)))
                .isEqualTo("2");

        assertThat(redisTemplate.getExpire(
                minuteKey(),
                TimeUnit.MILLISECONDS
        )).isBetween(1L, 60000L);

        assertThat(redisTemplate.getExpire(
                dayKey(QUOTA_DATE),
                TimeUnit.MILLISECONDS
        )).isBetween(1L, UNTIL_RESET.toMillis());
    }

    @Test
    void enforcesDailyLimitAndSeparatesQuotaDates() {
        assertThat(acquire(QUOTA_DATE, 100, 2)).isTrue();
        assertThat(acquire(QUOTA_DATE, 100, 2)).isTrue();
        assertThat(acquire(QUOTA_DATE, 100, 2)).isFalse();

        assertThat(acquire(QUOTA_DATE.plusDays(1), 100, 2)).isTrue();

        assertThat(redisTemplate.opsForValue().get(dayKey(QUOTA_DATE)))
                .isEqualTo("2");
        assertThat(redisTemplate.opsForValue().get(
                dayKey(QUOTA_DATE.plusDays(1))
        )).isEqualTo("1");
    }

    @Test
    void admitsOnlyLimitedRequestsUnderConcurrency() throws Exception {
        var executor = Executors.newFixedThreadPool(8);
        var start = new CountDownLatch(1);
        List<Future<Boolean>> results = new ArrayList<>();

        try {
            for (int index = 0; index < 20; index++) {
                results.add(executor.submit(() -> {
                    if (!start.await(5, TimeUnit.SECONDS)) {
                        throw new IllegalStateException(
                                "동시 요청 시작 신호를 받지 못했습니다."
                        );
                    }

                    return acquire(QUOTA_DATE, 5, 100);
                }));
            }

            start.countDown();

            int allowed = 0;
            for (Future<Boolean> result : results) {
                if (result.get(10, TimeUnit.SECONDS)) {
                    allowed++;
                }
            }

            assertThat(allowed).isEqualTo(5);
            assertThat(redisTemplate.opsForZSet().zCard(minuteKey()))
                    .isEqualTo(5L);
            assertThat(redisTemplate.opsForValue().get(dayKey(QUOTA_DATE)))
                    .isEqualTo("5");
        } finally {
            start.countDown();
            executor.shutdownNow();
            executor.awaitTermination(5, TimeUnit.SECONDS);
        }
    }

    private boolean acquire(
            LocalDate quotaDate,
            int minuteLimit,
            int dayLimit
    ) {
        return repository.tryAcquire(
                model,
                quotaDate,
                UNTIL_RESET,
                minuteLimit,
                dayLimit
        );
    }

    private String minuteKey() {
        return "ai:gemini:quota:{" + model + "}:minute";
    }

    private String dayKey(LocalDate date) {
        return "ai:gemini:quota:{" + model + "}:day:" + date;
    }
}