package com.shiori.main.repository;

import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Repository;
import tools.jackson.databind.ObjectMapper;

import java.time.Duration;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.Optional;

@Repository
@RequiredArgsConstructor
public class MainHeroDailySelectionRepository {

    private static final ZoneId SEOUL_ZONE = ZoneId.of("Asia/Seoul");

    private final StringRedisTemplate redisTemplate;

    private final ObjectMapper objectMapper;

    public Optional<Long> find(String type, LocalDate day) {
        String value = redisTemplate.opsForValue().get(key(type, day));
        return Optional.ofNullable(value).map(Long::valueOf);
    }

    public Long saveIfAbsent(String type, LocalDate day, Long selectedId) {
        Duration ttl = Duration.between(
                ZonedDateTime.now(SEOUL_ZONE),
                day.plusDays(1).atStartOfDay(SEOUL_ZONE)
        );

        if (ttl.isZero() || ttl.isNegative()) {
            return selectedId;
        }

        redisTemplate.opsForValue().setIfAbsent(
                key(type, day),
                selectedId.toString(),
                ttl
        );

        return find(type, day).orElse(selectedId);
    }

    private String key(String type, LocalDate day) {
        return "main:hero:" + type + ":" + day;
    }

    public Optional<MainHeroCommonSnapshot> findCommonSnapshot(LocalDate day) {
        String value = redisTemplate.opsForValue().get(commonSnapshotKey(day));

        if (value == null) {
            return Optional.empty();
        }

        return Optional.of(
                objectMapper.readValue(value, MainHeroCommonSnapshot.class)
        );
    }

    public MainHeroCommonSnapshot saveCommonSnapshotIfAbsent(
            LocalDate day,
            MainHeroCommonSnapshot snapshot
    ) {
        Duration ttl = Duration.between(
                ZonedDateTime.now(SEOUL_ZONE),
                day.plusDays(1).atStartOfDay(SEOUL_ZONE)
        );

        if (ttl.isZero() || ttl.isNegative()) {
            return snapshot;
        }

        redisTemplate.opsForValue().setIfAbsent(
                commonSnapshotKey(day),
                objectMapper.writeValueAsString(snapshot),
                ttl
        );

        return findCommonSnapshot(day).orElse(snapshot);
    }

    private String commonSnapshotKey(LocalDate day) {
        return "main:hero:common:" + day;
    }
}