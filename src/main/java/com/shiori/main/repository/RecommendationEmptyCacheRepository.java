package com.shiori.main.repository;

import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Repository;

import java.time.Duration;

@Repository
@RequiredArgsConstructor
public class RecommendationEmptyCacheRepository {

    private static final Duration EMPTY_TTL = Duration.ofMinutes(10);

    private final StringRedisTemplate redisTemplate;

    public boolean exists(Long userId) {
        return Boolean.TRUE.equals(redisTemplate.hasKey(key(userId)));
    }

    public void mark(Long userId) {
        redisTemplate.opsForValue().set(key(userId), "1", EMPTY_TTL);
    }

    public void clear(Long userId) {
        redisTemplate.delete(key(userId));
    }

    private String key(Long userId) {
        return "main:hero:personal:empty:" + userId;
    }
}