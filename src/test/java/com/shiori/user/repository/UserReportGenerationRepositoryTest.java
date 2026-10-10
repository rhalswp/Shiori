package com.shiori.user.repository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;

import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class UserReportGenerationRepositoryTest {

    private final StringRedisTemplate redis = mock(StringRedisTemplate.class);
    @SuppressWarnings("unchecked")
    private final ValueOperations<String, String> values = mock(ValueOperations.class);
    private UserReportGenerationRepository repository;

    @BeforeEach
    void setUp() {
        repository = new UserReportGenerationRepository(redis);
        when(redis.opsForValue()).thenReturn(values);
    }

    @Test
    void acquiresLeaseWithTokenAndBoundedLifetime() {
        when(values.setIfAbsent(eq("user:report:summary-lock:10"), anyString(), eq(Duration.ofMinutes(30))))
                .thenReturn(true);
        assertThat(repository.tryAcquire(10L)).hasValueSatisfying(token -> assertThat(token).isNotBlank());
    }

    @Test
    void doesNotAcquireOwnedLease() {
        when(values.setIfAbsent(anyString(), anyString(), any(Duration.class))).thenReturn(false);
        assertThat(repository.tryAcquire(10L)).isEmpty();
    }

    @Test
    void verifiesOwnershipAndSetsFifteenMinuteRetry() {
        when(values.get("user:report:summary-lock:10")).thenReturn("owner");
        assertThat(repository.isOwner(10L, "owner")).isTrue();
        assertThat(repository.isOwner(10L, "other")).isFalse();
        repository.blockRetry(10L);
        verify(values).set("user:report:retry:10", "1", Duration.ofMinutes(15));
    }
}
