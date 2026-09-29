package com.shiori.book.repository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.RedisScript;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class BookViewRateLimitRepositoryTest {

    @Mock
    private StringRedisTemplate redisTemplate;

    private BookViewRateLimitRepository repository;

    @BeforeEach
    void setUp() {
        repository =
                new BookViewRateLimitRepository(redisTemplate);
    }

    @Test
    void allowsRequestWithinLimit() {
        when(redisTemplate.execute(
                any(RedisScript.class),
                anyList(),
                any()
        )).thenReturn(30L);

        boolean allowed =
                repository.isAllowed("127.0.0.1");

        assertTrue(allowed);

        verify(redisTemplate).execute(
                any(RedisScript.class),
                eq(List.of(
                        "book:view:guest:rate:127.0.0.1"
                )),
                eq("60")
        );
    }

    @Test
    void rejectsRequestOverLimit() {
        when(redisTemplate.execute(
                any(RedisScript.class),
                anyList(),
                any()
        )).thenReturn(31L);

        boolean allowed =
                repository.isAllowed("127.0.0.1");

        assertFalse(allowed);
    }

    @Test
    void rejectsRequestWhenRedisReturnsNoCount() {
        when(redisTemplate.execute(
                any(RedisScript.class),
                anyList(),
                any()
        )).thenReturn(null);

        boolean allowed =
                repository.isAllowed("127.0.0.1");

        assertFalse(allowed);
    }

    @Test
    void normalizesMissingClientAddress() {
        when(redisTemplate.execute(
                any(RedisScript.class),
                anyList(),
                any()
        )).thenReturn(1L);

        boolean allowed =
                repository.isAllowed(null);

        assertTrue(allowed);

        verify(redisTemplate).execute(
                any(RedisScript.class),
                eq(List.of(
                        "book:view:guest:rate:unknown"
                )),
                eq("60")
        );
    }
}