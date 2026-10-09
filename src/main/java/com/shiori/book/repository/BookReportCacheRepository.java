package com.shiori.book.repository;

import com.shiori.book.dto.response.BookReportResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Repository;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.Objects;
import java.util.UUID;

@Slf4j
@Repository
@RequiredArgsConstructor
public class BookReportCacheRepository {

    private static final DefaultRedisScript<Long> STORE = script("""
            if (redis.call('GET', KEYS[2]) or '0') ~= ARGV[1]
                or redis.call('GET', KEYS[3]) ~= ARGV[2] then return 0 end
            redis.call('SET', KEYS[1], ARGV[3], 'PX', ARGV[4])
            return 1
            """);
    private static final DefaultRedisScript<Long> UPDATE_SUMMARY = script("""
            if (redis.call('GET', KEYS[2]) or '0') ~= ARGV[1]
                or redis.call('GET', KEYS[3]) ~= ARGV[2]
                or redis.call('GET', KEYS[1]) ~= ARGV[3] then return 0 end
            local ttl = redis.call('PTTL', KEYS[1])
            if ttl <= 0 then return 0 end
            redis.call('SET', KEYS[1], ARGV[4], 'PX', ttl)
            return 1
            """);
    private static final DefaultRedisScript<Long> IS_CURRENT = script("""
            if (redis.call('GET', KEYS[2]) or '0') == ARGV[1]
                and redis.call('GET', KEYS[3]) == ARGV[2]
                and redis.call('GET', KEYS[1]) == ARGV[3] then return 1 end
            return 0
            """);
    private static final DefaultRedisScript<Long> BLOCK_RETRY = script("""
            if (redis.call('GET', KEYS[2]) or '0') ~= ARGV[1]
                or redis.call('GET', KEYS[3]) ~= ARGV[2]
                or redis.call('GET', KEYS[1]) ~= ARGV[3] then return 0 end
            redis.call('SET', KEYS[4], '1', 'PX', ARGV[4])
            return 1
            """);
    private static final DefaultRedisScript<Long> RELEASE = script("""
            if redis.call('GET', KEYS[1]) == ARGV[1] then
                return redis.call('DEL', KEYS[1])
            end
            return 0
            """);
    private static final DefaultRedisScript<Long> INVALIDATE = script("""
            redis.call('SET', KEYS[2], ARGV[1], 'EX', 172800)
            redis.call('DEL', KEYS[1], KEYS[3])
            return 1
            """);

    private final StringRedisTemplate redisTemplate;
    private final ObjectMapper objectMapper;

    public Optional<CachedReport> find(Long bookId) {
        String json = redisTemplate.opsForValue().get(dataKey(bookId));
        if (json == null) {
            return Optional.empty();
        }
        try {
            BookReportResponse report = objectMapper.readValue(json, BookReportResponse.class);
            if (report == null || !Objects.equals(report.bookId(), bookId)
                    || report.generatedAt() == null || report.expiresAt() == null
                    || report.readerAnalysis() == null || report.emotionAnalysis() == null
                    || report.readerReaction() == null) {
                return Optional.empty();
            }
            return Optional.of(new CachedReport(json, report));
        } catch (JacksonException exception) {
            // 훼손된 캐시를 정상 데이터로 사용하지 않고 SQL 재집계로 복구
            log.warn("도서 리포트 캐시 해석 실패: bookId={}", bookId);
            return Optional.empty();
        }
    }

    public String findRevision(Long bookId) {
        String version = redisTemplate.opsForValue().get(revisionKey(bookId));
        return version == null ? "0" : version;
    }

    public Optional<String> tryAcquireStats(Long bookId) {
        return acquire(statsLockKey(bookId), Duration.ofMinutes(1));
    }

    public Optional<String> tryAcquireSummary(Long bookId) {
        // 대기열에서 기다리는 시간도 포함하며 중단된 작업은 임대 만료로 복구
        return acquire(summaryLockKey(bookId), Duration.ofMinutes(30));
    }

    public boolean storeIfCurrent(
            Long bookId, String token, String revision, BookReportResponse report
    ) {
        long ttl = Duration.between(Instant.now(), report.expiresAt().toInstant()).toMillis();
        if (ttl <= 0) {
            return false;
        }
        return succeeded(redisTemplate.execute(STORE,
                List.of(dataKey(bookId), revisionKey(bookId), statsLockKey(bookId)),
                revision, token, objectMapper.writeValueAsString(report), Long.toString(ttl)));
    }

    public boolean isSummaryCurrent(Long bookId, String token, String revision, String originalJson) {
        return succeeded(redisTemplate.execute(IS_CURRENT, summaryKeys(bookId),
                revision, token, originalJson));
    }

    public boolean updateSummaryIfCurrent(
            Long bookId, String token, String revision,
            CachedReport original, BookReportResponse updated
    ) {
        return succeeded(redisTemplate.execute(UPDATE_SUMMARY, summaryKeys(bookId),
                revision, token, original.json(), objectMapper.writeValueAsString(updated)));
    }

    public boolean isRetryBlocked(Long bookId) {
        return Boolean.TRUE.equals(redisTemplate.hasKey(retryKey(bookId)));
    }

    public void blockRetryIfCurrent(
            Long bookId, String token, String revision, String originalJson, Duration duration
    ) {
        redisTemplate.execute(BLOCK_RETRY,
                List.of(dataKey(bookId), revisionKey(bookId), summaryLockKey(bookId), retryKey(bookId)),
                revision, token, originalJson, Long.toString(duration.toMillis()));
    }

    public void invalidate(Long bookId) {
        redisTemplate.execute(INVALIDATE,
                List.of(dataKey(bookId), revisionKey(bookId), retryKey(bookId)),
                UUID.randomUUID().toString());
    }

    public void releaseStats(Long bookId, String token) {
        redisTemplate.execute(RELEASE, List.of(statsLockKey(bookId)), token);
    }

    public void releaseSummary(Long bookId, String token) {
        redisTemplate.execute(RELEASE, List.of(summaryLockKey(bookId)), token);
    }

    private Optional<String> acquire(String key, Duration ttl) {
        String token = UUID.randomUUID().toString();
        return Boolean.TRUE.equals(redisTemplate.opsForValue().setIfAbsent(key, token, ttl))
                ? Optional.of(token) : Optional.empty();
    }

    private List<String> summaryKeys(Long bookId) {
        return List.of(dataKey(bookId), revisionKey(bookId), summaryLockKey(bookId));
    }

    private static DefaultRedisScript<Long> script(String source) {
        return new DefaultRedisScript<>(source, Long.class);
    }

    private boolean succeeded(Long result) {
        return Long.valueOf(1).equals(result);
    }

    private String dataKey(Long id) {
        return "book:report:" + id;
    }

    private String revisionKey(Long id) {
        return "book:report:revision:" + id;
    }

    private String statsLockKey(Long id) {
        return "book:report:stats-lock:" + id;
    }

    private String summaryLockKey(Long id) {
        return "book:report:summary-lock:" + id;
    }

    private String retryKey(Long id) {
        return "book:report:retry:" + id;
    }

    public record CachedReport(String json, BookReportResponse report) {
    }
}
