package com.shiori.book.repository;

import com.shiori.book.dto.response.BookReportResponse;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.data.redis.connection.RedisStandaloneConfiguration;
import org.springframework.data.redis.connection.lettuce.LettuceClientConfiguration;
import org.springframework.data.redis.connection.lettuce.LettuceConnectionFactory;
import org.springframework.data.redis.core.StringRedisTemplate;
import tools.jackson.databind.json.JsonMapper;

import java.time.Duration;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

import static com.shiori.book.support.BookReportFixtures.*;
import static org.assertj.core.api.Assertions.assertThat;

@EnabledIfEnvironmentVariable(named = "RUN_REDIS_INTEGRATION_TESTS", matches = "true")
class BookReportCacheRepositoryIntegrationTest {

    private LettuceConnectionFactory factory;
    private StringRedisTemplate redis;
    private BookReportCacheRepository repository;
    private Long bookId;

    @BeforeEach
    void setUp() {
        // 실제 도서 ID와 겹치지 않는 테스트 전용 음수 키 사용
        bookId = -Math.max(1, UUID.randomUUID().getMostSignificantBits() & Long.MAX_VALUE);
        var server = new RedisStandaloneConfiguration(
                System.getenv().getOrDefault("REDIS_HOST", "localhost"),
                Integer.parseInt(System.getenv().getOrDefault("REDIS_PORT", "6379")));
        factory = new LettuceConnectionFactory(server, LettuceClientConfiguration.builder()
                .commandTimeout(Duration.ofSeconds(5)).shutdownTimeout(Duration.ofMillis(100)).build());
        factory.afterPropertiesSet();
        factory.start();
        redis = new StringRedisTemplate(factory);
        repository = new BookReportCacheRepository(redis, JsonMapper.builder().build());
    }

    @AfterEach
    void tearDown() {
        try {
            if (redis != null) {
                redis.delete(List.of(dataKey(), "book:report:revision:" + bookId,
                        "book:report:stats-lock:" + bookId, "book:report:summary-lock:" + bookId,
                        "book:report:retry:" + bookId));
            }
        } finally {
            if (factory != null) {
                factory.destroy();
            }
        }
    }

    @Test
    void supplementsSummaryWithoutExtendingCacheLifetime() {
        storeSnapshot();
        var cached = repository.find(bookId).orElseThrow();
        String token = repository.tryAcquireSummary(bookId).orElseThrow();
        redis.expire(dataKey(), Duration.ofMinutes(5));
        assertThat(repository.updateSummaryIfCurrent(
                bookId, token, "0", cached, cached.report().withSummary("요약"))).isTrue();
        assertThat(redis.getExpire(dataKey(), TimeUnit.MILLISECONDS)).isBetween(1L, 300000L);
        var updated = repository.find(bookId).orElseThrow().report();
        assertThat(updated.aiSummary()).isEqualTo("요약");
        assertThat(updated.generatedAt()).isEqualTo(cached.report().generatedAt());
        assertThat(updated.expiresAt()).isEqualTo(cached.report().expiresAt());
    }

    @Test
    void rejectsOldResultsAfterSourceInvalidation() {
        storeSnapshot();
        var cached = repository.find(bookId).orElseThrow();
        String token = repository.tryAcquireSummary(bookId).orElseThrow();
        repository.invalidate(bookId);
        assertThat(repository.updateSummaryIfCurrent(
                bookId, token, "0", cached, cached.report().withSummary("오래된 요약"))).isFalse();
        assertThat(repository.find(bookId)).isEmpty();
        assertThat(repository.findRevision(bookId)).isNotEqualTo("0");
        repository.blockRetryIfCurrent(bookId, token, "0", cached.json(), Duration.ofMinutes(15));
        assertThat(repository.isRetryBlocked(bookId)).isFalse();
    }

    @Test
    void preservesAnotherOwnersLockAndBlocksRepeatedAttempts() {
        storeSnapshot();
        String token = repository.tryAcquireSummary(bookId).orElseThrow();
        var cached = repository.find(bookId).orElseThrow();
        assertThat(repository.tryAcquireSummary(bookId)).isEmpty();
        repository.releaseSummary(bookId, "wrong-owner");
        assertThat(repository.isSummaryCurrent(bookId, token, "0", cached.json())).isTrue();
        repository.blockRetryIfCurrent(bookId, token, "0", cached.json(), Duration.ofMinutes(15));
        assertThat(repository.isRetryBlocked(bookId)).isTrue();
        repository.releaseSummary(bookId, token);
        assertThat(repository.tryAcquireSummary(bookId)).isPresent();
    }

    @Test
    void rejectsStatisticsBuiltBeforeInvalidation() {
        String token = repository.tryAcquireStats(bookId).orElseThrow();
        repository.invalidate(bookId);
        assertThat(repository.storeIfCurrent(bookId, token, "0", snapshot())).isFalse();
        assertThat(repository.find(bookId)).isEmpty();
    }

    private void storeSnapshot() {
        String token = repository.tryAcquireStats(bookId).orElseThrow();
        assertThat(repository.storeIfCurrent(bookId, token, "0", snapshot())).isTrue();
        repository.releaseStats(bookId, token);
    }

    private BookReportResponse snapshot() {
        var sample = reactionReport();
        return BookReportResponse.create(bookId, sample.bookTitle(), sample.bookAuthor(),
                sample.readerAnalysis(), sample.emotionAnalysis(), sample.readerReaction(), sample.generatedAt());
    }

    private String dataKey() {
        return "book:report:" + bookId;
    }
}
