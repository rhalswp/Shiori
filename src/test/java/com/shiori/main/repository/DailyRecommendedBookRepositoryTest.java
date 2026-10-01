package com.shiori.main.repository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;

import java.time.Duration;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DailyRecommendedBookRepositoryTest {

    @Mock
    private StringRedisTemplate redisTemplate;

    @Mock
    private ValueOperations<String, String> valueOperations;

    @InjectMocks
    private DailyRecommendedBookRepository repository;

    @BeforeEach
    void setUp() {
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
    }

    @Test
    void returnsAlreadySavedSelectionInsteadOfNewCandidates() {
        LocalDate today = LocalDate.now(ZoneId.of("Asia/Seoul"));
        String key = "main:recommended-books:" + today;

        when(valueOperations.get(key)).thenReturn("8,7,6,5");

        List<Long> result = repository.saveIfAbsent(
                today, List.of(1L, 2L, 3L, 4L)
        );

        assertEquals(List.of(8L, 7L, 6L, 5L), result);

        verify(valueOperations).setIfAbsent(
                eq(key),
                eq("1,2,3,4"),
                org.mockito.ArgumentMatchers.any(Duration.class)
        );
    }

    @Test
    void retainsTodaySelectionThroughoutFollowingSevenDays() {
        LocalDate today = LocalDate.now(ZoneId.of("Asia/Seoul"));
        String key = "main:recommended-books:" + today;

        when(valueOperations.get(key)).thenReturn("1,2,3,4");

        repository.saveIfAbsent(today, List.of(1L, 2L, 3L, 4L));

        ArgumentCaptor<Duration> ttlCaptor =
                ArgumentCaptor.forClass(Duration.class);

        verify(valueOperations).setIfAbsent(
                eq(key),
                eq("1,2,3,4"),
                ttlCaptor.capture()
        );

        Duration ttl = ttlCaptor.getValue();

        assertTrue(ttl.compareTo(Duration.ofDays(7)) > 0);
        assertTrue(ttl.compareTo(Duration.ofDays(8)) <= 0);
    }

    @Test
    void distinguishesMissingSelectionFromSavedEmptySelection() {
        LocalDate today = LocalDate.now(ZoneId.of("Asia/Seoul"));
        String key = "main:recommended-books:" + today;

        when(valueOperations.get(key)).thenReturn(null, "");

        assertTrue(repository.find(today).isEmpty());
        assertTrue(repository.find(today).orElseThrow().isEmpty());
    }
}