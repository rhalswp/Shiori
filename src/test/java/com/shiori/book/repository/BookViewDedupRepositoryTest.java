package com.shiori.book.repository;

import org.junit.jupiter.api.Test;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;

import java.time.Duration;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class BookViewDedupRepositoryTest {

    private final StringRedisTemplate redisTemplate =
            mock(StringRedisTemplate.class);

    @SuppressWarnings("unchecked")
    private final ValueOperations<String, String> valueOperations =
            mock(ValueOperations.class);

    private final BookViewDedupRepository repository =
            new BookViewDedupRepository(redisTemplate);

    @Test
    void acquiresFirstBookView() {
        when(redisTemplate.opsForValue())
                .thenReturn(valueOperations);

        when(valueOperations.setIfAbsent(
                "view:book:10:user:20",
                "1",
                Duration.ofMinutes(30)
        )).thenReturn(true);

        assertTrue(
                repository.tryAcquire(
                        10L,
                        "user:20"
                )
        );
    }

    @Test
    void rejectsDuplicateBookView() {
        when(redisTemplate.opsForValue())
                .thenReturn(valueOperations);

        when(valueOperations.setIfAbsent(
                "view:book:10:ip:127.0.0.1",
                "1",
                Duration.ofMinutes(30)
        )).thenReturn(false);

        assertFalse(
                repository.tryAcquire(
                        10L,
                        "ip:127.0.0.1"
                )
        );
    }

    @Test
    void releasesBookViewKey() {
        repository.release(
                10L,
                "user:20"
        );

        verify(redisTemplate).delete(
                "view:book:10:user:20"
        );
    }
}