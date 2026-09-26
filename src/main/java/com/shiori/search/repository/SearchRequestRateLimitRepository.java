package com.shiori.search.repository;

import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Repository;

import java.time.Duration;
import java.util.List;

@Repository
public class SearchRequestRateLimitRepository {

    private static final String SUGGEST_KEY_PREFIX =
            "search:suggest:rate:";

    private static final String PAGE_KEY_PREFIX =
            "search:page:rate:";

    private static final int REQUEST_LIMIT = 60;

    private static final Duration WINDOW =
            Duration.ofMinutes(1);

    private static final DefaultRedisScript<Long>
            INCREMENT_SCRIPT = new DefaultRedisScript<>(
            """
            local count =
                redis.call('INCR', KEYS[1])

            if count == 1 then
                redis.call(
                    'EXPIRE',
                    KEYS[1],
                    ARGV[1]
                )
            end

            return count
            """,
            Long.class
    );

    private final StringRedisTemplate redisTemplate;

    public SearchRequestRateLimitRepository(
            StringRedisTemplate redisTemplate
    ) {
        this.redisTemplate = redisTemplate;
    }

    // PR #28 추천 검색의 기존 제한을 유지한다.
    public boolean isAllowed(String clientIp) {
        return isAllowed(
                SUGGEST_KEY_PREFIX,
                clientIp
        );
    }

    // 도서 검색과 통합검색 페이지가 같은 제한을 공유한다.
    public boolean isPageAllowed(String clientIp) {
        return isAllowed(
                PAGE_KEY_PREFIX,
                clientIp
        );
    }

    private boolean isAllowed(
            String keyPrefix,
            String clientIp
    ) {
        String key = keyPrefix + normalizeIp(clientIp);

        Long count = redisTemplate.execute(
                INCREMENT_SCRIPT,
                List.of(key),
                Long.toString(WINDOW.toSeconds())
        );

        return count != null
                && count <= REQUEST_LIMIT;
    }

    private String normalizeIp(String clientIp) {
        return clientIp == null || clientIp.isBlank()
                ? "unknown"
                : clientIp;
    }
}