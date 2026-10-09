package com.shiori.ai.service;

import com.shiori.ai.config.GeminiQuotaProperties;
import com.shiori.ai.repository.GeminiQuotaRepository;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.Duration;
import java.time.ZoneId;

@Service
public class GeminiQuotaService {

    private static final ZoneId QUOTA_ZONE =
            ZoneId.of("America/Los_Angeles");

    private final GeminiQuotaRepository repository;
    private final GeminiQuotaProperties properties;
    private final Clock clock;

    public GeminiQuotaService(
            GeminiQuotaRepository repository,
            GeminiQuotaProperties properties,
            @Qualifier("geminiQuotaClock") Clock clock
    ) {
        this.repository = repository;
        this.properties = properties;
        this.clock = clock;
    }

    public boolean tryAcquire(String model) {
        if (model == null || model.isBlank()
                || properties.requestsPerMinute() <= 0
                || properties.requestsPerDay() <= 0) {
            throw new IllegalStateException(
                    "Gemini 모델과 공통 호출 제한 설정을 확인해 주세요."
            );
        }

        var now = clock.instant();
        var quotaDate = now.atZone(QUOTA_ZONE).toLocalDate();

        // 일일 초기화 시각은 태평양 시간 기준으로 계산
        var nextReset = quotaDate.plusDays(1)
                .atStartOfDay(QUOTA_ZONE)
                .toInstant();

        return repository.tryAcquire(
                model.strip(),
                quotaDate,
                Duration.between(now, nextReset),
                properties.requestsPerMinute(),
                properties.requestsPerDay()
        );
    }
}