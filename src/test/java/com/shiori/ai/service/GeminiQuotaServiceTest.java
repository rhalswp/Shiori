package com.shiori.ai.service;

import com.shiori.ai.config.GeminiQuotaProperties;
import com.shiori.ai.repository.GeminiQuotaRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class GeminiQuotaServiceTest {

    @Mock
    private GeminiQuotaRepository repository;

    @Test
    void calculatesPacificDateAndTimeUntilMidnight() {
        GeminiQuotaService service = serviceAt(
                "2026-10-09T06:30:00Z"
        );

        // 태평양 시간으로는 10월 8일 23시 30분
        when(repository.tryAcquire(
                "test-model",
                LocalDate.of(2026, 10, 8),
                Duration.ofMinutes(30),
                10,
                400
        )).thenReturn(true);

        assertThat(service.tryAcquire("test-model")).isTrue();

        verify(repository).tryAcquire(
                "test-model",
                LocalDate.of(2026, 10, 8),
                Duration.ofMinutes(30),
                10,
                400
        );
    }

    @Test
    void startsNewQuotaDateAtPacificMidnight() {
        GeminiQuotaService service = serviceAt(
                "2026-10-09T07:00:00Z"
        );

        when(repository.tryAcquire(
                "test-model",
                LocalDate.of(2026, 10, 9),
                Duration.ofHours(24),
                10,
                400
        )).thenReturn(true);

        assertThat(service.tryAcquire("test-model")).isTrue();

        verify(repository).tryAcquire(
                "test-model",
                LocalDate.of(2026, 10, 9),
                Duration.ofHours(24),
                10,
                400
        );
    }

    @Test
    void accountsForDaylightSavingTimeEnding() {
        GeminiQuotaService service = serviceAt(
                "2026-11-01T07:00:00Z"
        );

        // 서머타임 종료일은 다음 자정까지 25시간
        when(repository.tryAcquire(
                "test-model",
                LocalDate.of(2026, 11, 1),
                Duration.ofHours(25),
                10,
                400
        )).thenReturn(true);

        assertThat(service.tryAcquire("test-model")).isTrue();
    }

    @Test
    void returnsFalseWhenQuotaIsExceeded() {
        GeminiQuotaService service = serviceAt(
                "2026-10-09T07:00:00Z"
        );

        when(repository.tryAcquire(
                "test-model",
                LocalDate.of(2026, 10, 9),
                Duration.ofHours(24),
                10,
                400
        )).thenReturn(false);

        assertThat(service.tryAcquire("test-model")).isFalse();
    }

    @Test
    void stripsModelBeforeCheckingQuota() {
        GeminiQuotaService service = serviceAt(
                "2026-10-09T07:00:00Z"
        );

        service.tryAcquire(" test-model ");

        verify(repository).tryAcquire(
                "test-model",
                LocalDate.of(2026, 10, 9),
                Duration.ofHours(24),
                10,
                400
        );
    }

    @Test
    void rejectsMissingModelBeforeAccessingRedis() {
        GeminiQuotaService service = serviceAt(
                "2026-10-09T07:00:00Z"
        );

        assertThrows(
                IllegalStateException.class,
                () -> service.tryAcquire(null)
        );
        assertThrows(
                IllegalStateException.class,
                () -> service.tryAcquire(" ")
        );

        verifyNoInteractions(repository);
    }

    @Test
    void rejectsInvalidLimitsBeforeAccessingRedis() {
        Clock clock = fixedClock("2026-10-09T07:00:00Z");

        GeminiQuotaService invalidMinuteService =
                new GeminiQuotaService(
                        repository,
                        new GeminiQuotaProperties(0, 400),
                        clock
                );

        GeminiQuotaService invalidDayService =
                new GeminiQuotaService(
                        repository,
                        new GeminiQuotaProperties(10, 0),
                        clock
                );

        assertThrows(
                IllegalStateException.class,
                () -> invalidMinuteService.tryAcquire("test-model")
        );
        assertThrows(
                IllegalStateException.class,
                () -> invalidDayService.tryAcquire("test-model")
        );

        verifyNoInteractions(repository);
    }

    private GeminiQuotaService serviceAt(String instant) {
        return new GeminiQuotaService(
                repository,
                new GeminiQuotaProperties(10, 400),
                fixedClock(instant)
        );
    }

    private Clock fixedClock(String instant) {
        return Clock.fixed(
                Instant.parse(instant),
                ZoneOffset.UTC
        );
    }
}