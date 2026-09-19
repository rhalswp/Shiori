package com.shiori.auth.repository;

import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Repository;

import java.time.Duration;
import java.util.List;

@Repository
public class EmailVerificationRepository {

    private static final String CODE_KEY_PREFIX =
            "email:code:";

    private static final String VERIFIED_KEY_PREFIX =
            "email:verified:";

    private static final String COOLDOWN_KEY_PREFIX =
            "email:cooldown:";

    private static final Duration CODE_TTL =
            Duration.ofMinutes(5);

    private static final Duration VERIFIED_TTL =
            Duration.ofMinutes(10);

    private static final Duration COOLDOWN_TTL =
            Duration.ofSeconds(60);

    private final StringRedisTemplate redisTemplate;

    private static final String EMAIL_FAILURE_KEY_PREFIX =
            "email:verify:failure:email:";

    private static final String IP_FAILURE_KEY_PREFIX =
            "email:verify:failure:ip:";

    private static final int EMAIL_FAILURE_LIMIT = 5;

    private static final int IP_FAILURE_LIMIT = 20;

    private static final Duration FAILURE_TTL =
            Duration.ofMinutes(5);

    private static final DefaultRedisScript<Long>
            SAVE_CODE_SCRIPT = new DefaultRedisScript<>(
            """
            if redis.call('EXISTS', KEYS[2]) == 1 then
                return 0
            end

            redis.call(
                'SET',
                KEYS[1],
                ARGV[1],
                'EX',
                ARGV[2]
            )
            redis.call(
                'SET',
                KEYS[2],
                ARGV[1],
                'EX',
                ARGV[3]
            )

            return 1
            """,
            Long.class
    );

    private static final DefaultRedisScript<Long>
            ROLLBACK_CODE_SCRIPT = new DefaultRedisScript<>(
            """
            if redis.call('GET', KEYS[1]) == ARGV[1] then
                redis.call('DEL', KEYS[1])
            end

            if redis.call('GET', KEYS[2]) == ARGV[1] then
                redis.call('DEL', KEYS[2])
            end

            return 1
            """,
            Long.class
    );

    private static final DefaultRedisScript<Long>
            VERIFY_CODE_SCRIPT = new DefaultRedisScript<>(
            """
            local emailFailures =
                tonumber(redis.call('GET', KEYS[3]) or '0')
            local ipFailures =
                tonumber(redis.call('GET', KEYS[4]) or '0')

            if emailFailures >= tonumber(ARGV[2])
                or ipFailures >= tonumber(ARGV[3]) then
                return -2
            end

            local savedCode = redis.call('GET', KEYS[1])

            if not savedCode then
                return -1
            end

            if savedCode == ARGV[1] then
                redis.call(
                    'SET',
                    KEYS[2],
                    'true',
                    'EX',
                    ARGV[5]
                )
                redis.call('DEL', KEYS[1])
                redis.call('DEL', KEYS[3])

                return 1
            end

            emailFailures = redis.call('INCR', KEYS[3])

            if emailFailures == 1 then
                redis.call('EXPIRE', KEYS[3], ARGV[4])
            end

            ipFailures = redis.call('INCR', KEYS[4])

            if ipFailures == 1 then
                redis.call('EXPIRE', KEYS[4], ARGV[4])
            end

            if emailFailures >= tonumber(ARGV[2]) then
                redis.call('DEL', KEYS[1])
            end

            if emailFailures >= tonumber(ARGV[2])
                or ipFailures >= tonumber(ARGV[3]) then
                return -2
            end

            return 0
            """,
            Long.class
    );

    public EmailVerificationRepository(
            StringRedisTemplate redisTemplate
    ) {
        this.redisTemplate = redisTemplate;
    }

    public boolean trySaveCode(String email, String code) {
        Long result = redisTemplate.execute(
                SAVE_CODE_SCRIPT,
                List.of(
                        createCodeKey(email),
                        createCooldownKey(email)
                ),
                code,
                Long.toString(CODE_TTL.toSeconds()),
                Long.toString(COOLDOWN_TTL.toSeconds())
        );

        return Long.valueOf(1L).equals(result);
    }

    public void rollbackCode(String email, String code) {
        redisTemplate.execute(
                ROLLBACK_CODE_SCRIPT,
                List.of(
                        createCodeKey(email),
                        createCooldownKey(email)
                ),
                code
        );
    }

    public EmailVerificationResult verifyCode(
            String email,
            String submittedCode,
            String clientIp
    ) {
        Long result = redisTemplate.execute(
                VERIFY_CODE_SCRIPT,
                List.of(
                        createCodeKey(email),
                        createVerifiedKey(email),
                        createEmailFailureKey(email),
                        createIpFailureKey(clientIp)
                ),
                submittedCode,
                Integer.toString(EMAIL_FAILURE_LIMIT),
                Integer.toString(IP_FAILURE_LIMIT),
                Long.toString(FAILURE_TTL.toSeconds()),
                Long.toString(VERIFIED_TTL.toSeconds())
        );

        if (result == null) {
            throw new IllegalStateException(
                    "이메일 인증 결과를 확인할 수 없습니다."
            );
        }

        return switch (result.intValue()) {
            case 1 -> EmailVerificationResult.SUCCESS;
            case 0 -> EmailVerificationResult.INVALID;
            case -1 -> EmailVerificationResult.EXPIRED;
            case -2 -> EmailVerificationResult.BLOCKED;
            default -> throw new IllegalStateException(
                    "알 수 없는 이메일 인증 결과입니다."
            );
        };
    }

    private String createEmailFailureKey(String email) {
        return EMAIL_FAILURE_KEY_PREFIX + email;
    }

    private String createIpFailureKey(String clientIp) {
        return IP_FAILURE_KEY_PREFIX + clientIp;
    }

    public boolean isVerified(String email) {
        return Boolean.TRUE.equals(
                redisTemplate.hasKey(
                        createVerifiedKey(email)
                )
        );
    }

    public void deleteVerified(String email) {
        redisTemplate.delete(createVerifiedKey(email));
    }

    private String createCodeKey(String email) {
        return CODE_KEY_PREFIX + email;
    }

    private String createVerifiedKey(String email) {
        return VERIFIED_KEY_PREFIX + email;
    }

    private String createCooldownKey(String email) {
        return COOLDOWN_KEY_PREFIX + email;
    }
}
