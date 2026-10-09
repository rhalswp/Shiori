package com.shiori.main.repository;

import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Repository;

import java.time.Duration;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
@RequiredArgsConstructor
public class RecommendationRefreshRepository {

    private static final String KEY_PREFIX = "main:hero:personal:";

    // 서버가 중단돼도 다음 갱신 요청이 영구적으로 막히지 않도록 함
    private static final Duration LOCK_TTL = Duration.ofMinutes(5);

    // 처리 중 생긴 새 변경 요청이나 다른 작업의 잠금은 삭제하지 않음
    private static final DefaultRedisScript<Long> DELETE_IF_MATCHED =
            new DefaultRedisScript<>(
                    """
                    if redis.call('GET', KEYS[1]) == ARGV[1] then
                        return redis.call('DEL', KEYS[1])
                    end
                    return 0
                    """,
                    Long.class
            );

    private final StringRedisTemplate redisTemplate;

    public void markRefreshNeeded(Long userId) {
        // 갱신 중 선호가 다시 바뀌면 서로 다른 변경으로 구분
        redisTemplate.opsForValue().set(
                refreshKey(userId),
                UUID.randomUUID().toString()
        );
    }

    public Optional<String> findRefreshVersion(Long userId) {
        return Optional.ofNullable(
                redisTemplate.opsForValue().get(refreshKey(userId))
        );
    }

    public boolean clearIfUnchanged(Long userId, String version) {
        return deleteIfMatched(refreshKey(userId), version);
    }

    public Optional<String> tryAcquire(Long userId) {
        String token = UUID.randomUUID().toString();
        Boolean acquired = redisTemplate.opsForValue().setIfAbsent(
                lockKey(userId), token, LOCK_TTL
        );

        return Boolean.TRUE.equals(acquired)
                ? Optional.of(token)
                : Optional.empty();
    }

    public boolean renew(Long userId, String token) {
        Long renewed = redisTemplate.execute(
                RENEW_IF_OWNED,
                List.of(lockKey(userId)),
                token,
                Long.toString(LOCK_TTL.toMillis())
        );

        return Long.valueOf(1L).equals(renewed);
    }

    public void release(Long userId, String token) {
        deleteIfMatched(lockKey(userId), token);
    }

    private boolean deleteIfMatched(String key, String value) {
        Long deleted = redisTemplate.execute(
                DELETE_IF_MATCHED,
                List.of(key),
                value
        );

        return Long.valueOf(1L).equals(deleted);
    }

    // 자신이 획득한 잠금만 연장, 다른 작업의 잠금은 건드리지 않음
    private static final DefaultRedisScript<Long> RENEW_IF_OWNED =
            new DefaultRedisScript<>(
                    """
                    if redis.call('GET', KEYS[1]) == ARGV[1] then
                        return redis.call('PEXPIRE', KEYS[1], ARGV[2])
                    end
                    return 0
                    """,
                    Long.class
            );

    // 갱신 필요 표시는 작업이 끝날 때까지 유지, 실행 잠금은 별도로 만료
    private String refreshKey(Long userId) {
        return KEY_PREFIX + "refresh-needed:" + userId;
    }

    private String lockKey(Long userId) {
        return KEY_PREFIX + "refresh-lock:" + userId;
    }
}
