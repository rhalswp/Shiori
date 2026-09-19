package com.shiori.auth.repository;

import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Repository;

import java.time.Duration;
import java.util.Optional;

@Repository
public class RefreshTokenRepository {

    private static final String KEY_PREFIX = "refresh:";

    private final StringRedisTemplate redisTemplate;

    public RefreshTokenRepository(
            StringRedisTemplate redisTemplate
    ) {
        this.redisTemplate = redisTemplate;
    }

    public void save(
            Long userId,
            String refreshToken,
            Duration expiration
    ) {
        redisTemplate.opsForValue().set(
                createKey(userId),
                refreshToken,
                expiration
        );
    }

    public Optional<String> findByUserId(Long userId) {
        String refreshToken = redisTemplate
                .opsForValue()
                .get(createKey(userId));

        return Optional.ofNullable(refreshToken);
    }

    public void deleteByUserId(Long userId) {
        redisTemplate.delete(createKey(userId));
    }

    private String createKey(Long userId) {
        return KEY_PREFIX + userId;
    }
}