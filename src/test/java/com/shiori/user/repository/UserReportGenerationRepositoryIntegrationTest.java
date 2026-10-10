package com.shiori.user.repository;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.data.redis.connection.lettuce.LettuceConnectionFactory;
import org.springframework.data.redis.core.StringRedisTemplate;

import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

import static org.assertj.core.api.Assertions.assertThat;

@EnabledIfEnvironmentVariable(named = "RUN_REDIS_INTEGRATION_TESTS", matches = "true")
class UserReportGenerationRepositoryIntegrationTest {

    private LettuceConnectionFactory factory;
    private StringRedisTemplate redis;
    private UserReportGenerationRepository repository;
    private Long reportId;

    @BeforeEach
    void setUp() {
        String host = System.getenv().getOrDefault("REDIS_HOST", "localhost");
        int port = Integer.parseInt(System.getenv().getOrDefault("REDIS_PORT", "6379"));
        factory = new LettuceConnectionFactory(host, port);
        factory.afterPropertiesSet();
        factory.start();
        redis = new StringRedisTemplate(factory);
        redis.afterPropertiesSet();
        repository = new UserReportGenerationRepository(redis);
        // 실제 양수 리포트 ID와 겹치지 않는 테스트 키만 생성
        reportId = -ThreadLocalRandom.current().nextLong(1, Long.MAX_VALUE);
    }

    @AfterEach
    void tearDown() {
        if (redis != null && reportId != null) {
            redis.delete(List.of("user:report:summary-lock:" + reportId, "user:report:retry:" + reportId));
        }
        if (factory != null) {
            factory.destroy();
        }
    }

    @Test
    void onlyOwnerCanReleaseLease() {
        String token = repository.tryAcquire(reportId).orElseThrow();
        assertThat(repository.tryAcquire(reportId)).isEmpty();
        repository.release(reportId, "wrong-owner");
        assertThat(repository.isOwner(reportId, token)).isTrue();
        repository.release(reportId, token);
        assertThat(repository.tryAcquire(reportId)).isPresent();
    }

    @Test
    void cooldownIsScopedToSnapshotAndExpires() {
        repository.blockRetry(reportId);
        assertThat(repository.isRetryBlocked(reportId)).isTrue();
        assertThat(repository.isRetryBlocked(reportId - 1)).isFalse();
        Long seconds = redis.getExpire("user:report:retry:" + reportId);
        assertThat(seconds).isBetween(890L, 900L);
    }
}
