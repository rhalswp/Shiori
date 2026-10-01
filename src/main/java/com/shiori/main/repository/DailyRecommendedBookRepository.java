package com.shiori.main.repository;

import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Repository;

import java.time.Duration;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Repository
@RequiredArgsConstructor
public class DailyRecommendedBookRepository {

    private static final ZoneId SEOUL_ZONE = ZoneId.of("Asia/Seoul");

    private final StringRedisTemplate redisTemplate;

    public Optional<List<Long>> find(LocalDate day) {
        String value = redisTemplate.opsForValue().get(key(day));

        if (value == null) {
            return Optional.empty();
        }
        if (value.isBlank()) {
            return Optional.of(List.of());
        }

        List<Long> bookIds = Arrays.stream(value.split(","))
                .map(Long::valueOf)
                .toList();
        return Optional.of(bookIds);
    }

    public List<Long> saveIfAbsent(LocalDate day, List<Long> bookIds) {
        // 오늘 선정 결과를 이후 7일 동안 중복 제외에 사용한다.
        Duration ttl = Duration.between(
                ZonedDateTime.now(SEOUL_ZONE),
                day.plusDays(8).atStartOfDay(SEOUL_ZONE)
        );

        if (ttl.isZero() || ttl.isNegative()) {
            return bookIds;
        }

        String value = bookIds.stream()
                .map(String::valueOf)
                .collect(Collectors.joining(","));

        redisTemplate.opsForValue().setIfAbsent(key(day), value, ttl);
        return find(day).orElse(bookIds);
    }

    private String key(LocalDate day) {
        return "main:recommended-books:" + day;
    }
}