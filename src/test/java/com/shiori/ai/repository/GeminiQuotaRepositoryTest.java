package com.shiori.ai.repository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.RedisScript;

import java.time.Duration;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class GeminiQuotaRepositoryTest {

    private static final String MODEL = "test-model";
    private static final LocalDate QUOTA_DATE =
            LocalDate.of(2026, 10, 9);
    private static final Duration UNTIL_RESET =
            Duration.ofHours(2);

    @Mock
    private StringRedisTemplate redisTemplate;

    private GeminiQuotaRepository repository;

    @BeforeEach
    void setUp() {
        repository = new GeminiQuotaRepository(redisTemplate);
    }

    @Test
    void returnsTrueWhenQuotaIsAcquired() {
        stubResult(1L);

        assertThat(acquire()).isTrue();
    }

    @Test
    void returnsFalseWhenQuotaIsExceeded() {
        stubResult(0L);

        assertThat(acquire()).isFalse();
    }

    @Test
    void returnsFalseWhenRedisReturnsNoResult() {
        stubResult(null);

        assertThat(acquire()).isFalse();
    }

    @Test
    void passesSharedKeysLimitsAndResetDuration() {
        stubResult(1L);

        acquire();

        ArgumentCaptor<String> requestId =
                ArgumentCaptor.forClass(String.class);

        verify(redisTemplate).execute(
                org.mockito.ArgumentMatchers
                        .<RedisScript<Long>>any(),
                eq(List.of(
                        "ai:gemini:quota:{test-model}:minute",
                        "ai:gemini:quota:{test-model}:day:2026-10-09"
                )),
                eq("10"),
                eq("400"),
                eq("7200000"),
                requestId.capture()
        );

        assertThat(UUID.fromString(requestId.getValue()))
                .isNotNull();
    }

    @Test
    void usesDifferentRequestIdsForEachAttempt() {
        stubResult(1L);

        acquire();
        acquire();

        ArgumentCaptor<String> requestId =
                ArgumentCaptor.forClass(String.class);

        verify(redisTemplate, times(2)).execute(
                org.mockito.ArgumentMatchers
                        .<RedisScript<Long>>any(),
                anyList(),
                eq("10"),
                eq("400"),
                eq("7200000"),
                requestId.capture()
        );

        assertThat(requestId.getAllValues())
                .doesNotHaveDuplicates();
    }

    @Test
    void propagatesRedisFailureWithoutRetry() {
        when(redisTemplate.execute(
                org.mockito.ArgumentMatchers
                        .<RedisScript<Long>>any(),
                anyList(),
                anyString(),
                anyString(),
                anyString(),
                anyString()
        )).thenThrow(new IllegalStateException(
                "Redis 연결에 실패했습니다."
        ));

        assertThrows(IllegalStateException.class, this::acquire);

        verify(redisTemplate, times(1)).execute(
                org.mockito.ArgumentMatchers
                        .<RedisScript<Long>>any(),
                anyList(),
                anyString(),
                anyString(),
                anyString(),
                anyString()
        );
    }

    private boolean acquire() {
        return repository.tryAcquire(
                MODEL,
                QUOTA_DATE,
                UNTIL_RESET,
                10,
                400
        );
    }

    private void stubResult(Long result) {
        when(redisTemplate.execute(
                org.mockito.ArgumentMatchers
                        .<RedisScript<Long>>any(),
                anyList(),
                anyString(),
                anyString(),
                anyString(),
                anyString()
        )).thenReturn(result);
    }
}