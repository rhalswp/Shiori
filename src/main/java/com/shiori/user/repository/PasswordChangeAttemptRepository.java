package com.shiori.user.repository;

import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Repository;

import java.time.Duration;
import java.util.List;

@Repository
public class PasswordChangeAttemptRepository {

    private static final String USER_FAILURE_KEY_PREFIX =
            "password:change:failure:user:";

    private static final String IP_FAILURE_KEY_PREFIX =
            "password:change:failure:ip:";

    private static final int USER_FAILURE_LIMIT = 5;
    private static final int IP_FAILURE_LIMIT = 20;

    private static final Duration FAILURE_TTL =
            Duration.ofMinutes(5);

    private static final DefaultRedisScript<Long>
            RECORD_FAILURE_SCRIPT = new DefaultRedisScript<>(
            """
            local userFailures =
                redis.call('INCR', KEYS[1])

            if userFailures == 1 then
                redis.call(
                    'EXPIRE',
                    KEYS[1],
                    ARGV[3]
                )
            end

            local ipFailures =
                redis.call('INCR', KEYS[2])

            if ipFailures == 1 then
                redis.call(
                    'EXPIRE',
                    KEYS[2],
                    ARGV[3]
                )
            end

            if userFailures >= tonumber(ARGV[1])
                or ipFailures >= tonumber(ARGV[2]) then
                return 1
            end

            return 0
            """,
            Long.class
    );

    private final StringRedisTemplate redisTemplate;

    public PasswordChangeAttemptRepository(
            StringRedisTemplate redisTemplate
    ) {
        this.redisTemplate = redisTemplate;
    }

    public boolean isBlocked(
            Long userId,
            String clientIp
    ) {
        String userFailure =
                redisTemplate.opsForValue().get(
                        createUserFailureKey(userId)
                );

        String ipFailure =
                redisTemplate.opsForValue().get(
                        createIpFailureKey(clientIp)
                );

        return parseCount(userFailure) >= USER_FAILURE_LIMIT
                || parseCount(ipFailure) >= IP_FAILURE_LIMIT;
    }

    public boolean recordFailure(
            Long userId,
            String clientIp
    ) {
        Long result = redisTemplate.execute(
                RECORD_FAILURE_SCRIPT,
                List.of(
                        createUserFailureKey(userId),
                        createIpFailureKey(clientIp)
                ),
                Integer.toString(USER_FAILURE_LIMIT),
                Integer.toString(IP_FAILURE_LIMIT),
                Long.toString(FAILURE_TTL.toSeconds())
        );

        return Long.valueOf(1L).equals(result);
    }

    public void clearUserFailures(Long userId) {
        redisTemplate.delete(
                createUserFailureKey(userId)
        );
    }

    private int parseCount(String value) {
        return value == null
                ? 0
                : Integer.parseInt(value);
    }

    private String createUserFailureKey(Long userId) {
        return USER_FAILURE_KEY_PREFIX + userId;
    }

    private String createIpFailureKey(String clientIp) {
        return IP_FAILURE_KEY_PREFIX + clientIp;
    }
}