package com.shiori.main.repository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;
import org.springframework.data.redis.core.script.RedisScript;

import java.time.Duration;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RecommendationRefreshRepositoryTest {

    private static final String KEY =
            "main:hero:personal:refresh-needed:7";

    private static final String LOCK_KEY =
            "main:hero:personal:refresh-lock:7";

    @Mock
    private StringRedisTemplate redisTemplate;

    @Mock
    private ValueOperations<String, String> valueOperations;

    private RecommendationRefreshRepository repository;

    @BeforeEach
    void setUp() {
        repository = new RecommendationRefreshRepository(redisTemplate);
    }

    @Test
    void assignsNewVersionForEachChange() {
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);

        repository.markRefreshNeeded(7L);
        repository.markRefreshNeeded(7L);

        ArgumentCaptor<String> versions =
                ArgumentCaptor.forClass(String.class);

        verify(valueOperations, org.mockito.Mockito.times(2))
                .set(eq(KEY), versions.capture());

        List<String> captured = versions.getAllValues();
        assertFalse(captured.get(0).isBlank());
        assertFalse(captured.get(1).isBlank());
        assertNotEquals(captured.get(0), captured.get(1));
    }

    @Test
    void findsStoredVersion() {
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        when(valueOperations.get(KEY)).thenReturn("version-1");

        assertEquals(
                Optional.of("version-1"),
                repository.findRefreshVersion(7L)
        );
    }

    @Test
    void returnsEmptyWhenNoRefreshIsNeeded() {
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        when(valueOperations.get(KEY)).thenReturn(null);

        assertTrue(repository.findRefreshVersion(7L).isEmpty());
    }

    @Test
    void returnsTrueWhenConditionalDeletionSucceeds() {
        when(redisTemplate.execute(
                org.mockito.ArgumentMatchers.<RedisScript<Long>>any(),
                eq(List.of(KEY)),
                eq("version-1")
        )).thenReturn(1L);

        assertTrue(repository.clearIfUnchanged(7L, "version-1"));
    }

    @Test
    void returnsTokenWhenLockIsAcquired() {
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        when(valueOperations.setIfAbsent(
                eq(LOCK_KEY), anyString(), eq(Duration.ofMinutes(5))
        )).thenReturn(true);

        Optional<String> token = repository.tryAcquire(7L);

        assertTrue(token.isPresent());
        assertFalse(token.orElseThrow().isBlank());
    }

    @Test
    void returnsEmptyWhenAnotherRefreshOwnsLock() {
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        when(valueOperations.setIfAbsent(
                eq(LOCK_KEY), anyString(), eq(Duration.ofMinutes(5))
        )).thenReturn(false);

        assertTrue(repository.tryAcquire(7L).isEmpty());
    }

    @Test
    void releasesUsingOwnerToken() {
        repository.release(7L, "owner-token");

        verify(redisTemplate).execute(
                org.mockito.ArgumentMatchers.<RedisScript<Long>>any(),
                eq(List.of(LOCK_KEY)),
                eq("owner-token")
        );
    }

    @Test
    void returnsFalseWhenConditionalDeletionDoesNotOccur() {
        when(redisTemplate.execute(
                org.mockito.ArgumentMatchers.<RedisScript<Long>>any(),
                eq(List.of(KEY)),
                eq("version-1")
        )).thenReturn(0L);

        assertFalse(repository.clearIfUnchanged(7L, "version-1"));
    }

    @Test
    void returnsTrueWhenLockRenewalSucceeds() {
        when(redisTemplate.execute(
                org.mockito.ArgumentMatchers.<RedisScript<Long>>any(),
                eq(List.of(LOCK_KEY)),
                eq("owner-token"),
                eq("300000")
        )).thenReturn(1L);

        assertTrue(repository.renew(7L, "owner-token"));
    }

    @Test
    void returnsFalseWhenLockRenewalFails() {
        when(redisTemplate.execute(
                org.mockito.ArgumentMatchers.<RedisScript<Long>>any(),
                eq(List.of(LOCK_KEY)),
                eq("owner-token"),
                eq("300000")
        )).thenReturn(0L);

        assertFalse(repository.renew(7L, "owner-token"));
    }
}
