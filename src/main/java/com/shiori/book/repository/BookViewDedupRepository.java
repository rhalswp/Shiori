package com.shiori.book.repository;

import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Repository;

import java.time.Duration;

@Repository
public class BookViewDedupRepository {

    private static final Duration VIEW_TTL =
            Duration.ofMinutes(30);

    private final StringRedisTemplate redisTemplate;

    public BookViewDedupRepository(
            StringRedisTemplate redisTemplate
    ) {
        this.redisTemplate = redisTemplate;
    }

    public boolean tryAcquire(
            Long bookId,
            String viewerKey
    ) {
        Boolean stored = redisTemplate.opsForValue()
                .setIfAbsent(
                        key(bookId, viewerKey),
                        "1",
                        VIEW_TTL
                );

        return Boolean.TRUE.equals(stored);
    }

    public void release(
            Long bookId,
            String viewerKey
    ) {
        redisTemplate.delete(
                key(bookId, viewerKey)
        );
    }

    private String key(
            Long bookId,
            String viewerKey
    ) {
        return "view:book:"
                + bookId
                + ":"
                + viewerKey;
    }
}