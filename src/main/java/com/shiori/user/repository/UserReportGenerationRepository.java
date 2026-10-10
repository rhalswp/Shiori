package com.shiori.user.repository;

import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Repository;

import java.time.Duration;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
@RequiredArgsConstructor
public class UserReportGenerationRepository {

    private static final DefaultRedisScript<Long> RELEASE = new DefaultRedisScript<>("""
            if redis.call('GET', KEYS[1]) == ARGV[1] then
                return redis.call('DEL', KEYS[1])
            end
            return 0
            """, Long.class);

    private final StringRedisTemplate redisTemplate;

    public Optional<String> tryAcquire(Long reportId) {
        String token = UUID.randomUUID().toString();
        return Boolean.TRUE.equals(redisTemplate.opsForValue().setIfAbsent(
                lockKey(reportId), token, Duration.ofMinutes(30))) ? Optional.of(token) : Optional.empty();
    }

    public boolean isOwner(Long reportId, String token) {
        return token.equals(redisTemplate.opsForValue().get(lockKey(reportId)));
    }

    public boolean isRetryBlocked(Long reportId) {
        return Boolean.TRUE.equals(redisTemplate.hasKey(retryKey(reportId)));
    }

    public void blockRetry(Long reportId) {
        redisTemplate.opsForValue().set(retryKey(reportId), "1", Duration.ofMinutes(15));
    }

    public void release(Long reportId, String token) {
        redisTemplate.execute(RELEASE, List.of(lockKey(reportId)), token);
    }

    private String lockKey(Long reportId) {
        return "user:report:summary-lock:" + reportId;
    }

    private String retryKey(Long reportId) {
        return "user:report:retry:" + reportId;
    }
}
