package com.shiori.ai.repository;

import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Repository;

import java.time.Duration;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@Repository
@RequiredArgsConstructor
public class GeminiQuotaRepository {

    private static final DefaultRedisScript<Long> ACQUIRE =
            new DefaultRedisScript<>(
                    """
                    local time = redis.call('TIME')
                    local now = tonumber(time[1]) * 1000
                            + math.floor(tonumber(time[2]) / 1000)

                    local minuteLimit = tonumber(ARGV[1])
                    local dayLimit = tonumber(ARGV[2])
                    local dayTtl = tonumber(ARGV[3])

                    redis.call(
                        'ZREMRANGEBYSCORE',
                        KEYS[1],
                        '-inf',
                        now - 60000
                    )

                    local minuteCount = redis.call('ZCARD', KEYS[1])
                    local dayCount = tonumber(
                        redis.call('GET', KEYS[2]) or '0'
                    )

                    if minuteCount >= minuteLimit
                            or dayCount >= dayLimit then
                        return 0
                    end

                    redis.call('ZADD', KEYS[1], now, ARGV[4])
                    redis.call('PEXPIRE', KEYS[1], 60000)

                    redis.call('INCR', KEYS[2])
                    redis.call('PEXPIRE', KEYS[2], dayTtl)

                    return 1
                    """,
                    Long.class
            );

    private final StringRedisTemplate redisTemplate;

    public boolean tryAcquire(
            String model,
            LocalDate quotaDate,
            Duration untilReset,
            int requestsPerMinute,
            int requestsPerDay
    ) {
        String prefix = "ai:gemini:quota:{" + model + "}:";

        Long result = redisTemplate.execute(
                ACQUIRE,
                List.of(
                        prefix + "minute",
                        prefix + "day:" + quotaDate
                ),
                Integer.toString(requestsPerMinute),
                Integer.toString(requestsPerDay),
                Long.toString(
                        Math.max(1L, untilReset.toMillis())
                ),
                UUID.randomUUID().toString()
        );

        return Long.valueOf(1L).equals(result);
    }
}