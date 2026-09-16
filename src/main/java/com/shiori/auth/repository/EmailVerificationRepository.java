package com.shiori.auth.repository;

import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Repository;

import java.time.Duration;
import java.util.Optional;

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

    public EmailVerificationRepository(
            StringRedisTemplate redisTemplate
    ) {
        this.redisTemplate = redisTemplate;
    }

    public void saveCode(String email, String code) {
        redisTemplate.opsForValue().set(
                createCodeKey(email),
                code,
                CODE_TTL
        );
    }

    public Optional<String> findCode(String email) {
        String code = redisTemplate.opsForValue()
                .get(createCodeKey(email));

        return Optional.ofNullable(code);
    }

    public void deleteCode(String email) {
        redisTemplate.delete(createCodeKey(email));
    }

    public void saveVerified(String email) {
        redisTemplate.opsForValue().set(
                createVerifiedKey(email),
                "true",
                VERIFIED_TTL
        );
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

    public void startCooldown(String email) {
        redisTemplate.opsForValue().set(
                createCooldownKey(email),
                "true",
                COOLDOWN_TTL
        );
    }

    public boolean isCooldownActive(String email) {
        return Boolean.TRUE.equals(
                redisTemplate.hasKey(
                        createCooldownKey(email)
                )
        );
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

    public void deleteCooldown(String email) {
        redisTemplate.delete(createCooldownKey(email));
    }
}