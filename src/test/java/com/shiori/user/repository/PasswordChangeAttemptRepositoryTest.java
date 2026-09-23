package com.shiori.user.repository;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.data.redis.test.autoconfigure.DataRedisTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DataRedisTest
@Import(PasswordChangeAttemptRepository.class)
class PasswordChangeAttemptRepositoryTest {

    private static final Long USER_ID = Long.valueOf(10001);

    private final PasswordChangeAttemptRepository repository;
    private final StringRedisTemplate redisTemplate;

    private String clientIp;
    private final List<Long> userIds = new ArrayList<>();

    @Autowired
    PasswordChangeAttemptRepositoryTest(
            PasswordChangeAttemptRepository repository,
            StringRedisTemplate redisTemplate
    ) {
        this.repository = repository;
        this.redisTemplate = redisTemplate;
    }

    @BeforeEach
    void setUp() {
        clientIp =
                "password-test-" +
                        UUID.randomUUID() +
                        "-ip";

        userIds.add(USER_ID);
    }

    @AfterEach
    void cleanUp() {
        List<String> keys = new ArrayList<>();

        for (Long userId : userIds) {
            keys.add(
                    "password:change:failure:user:" +
                            userId
            );
        }

        keys.add(
                "password:change:failure:ip:" +
                        clientIp
        );

        redisTemplate.delete(keys);
        userIds.clear();
    }

    @Test
    void blocksAfterFiveFailuresForUser() {
        for (int attempt = 1; attempt < 5; attempt++) {
            assertFalse(
                    repository.recordFailure(
                            USER_ID,
                            clientIp
                    )
            );
        }

        assertTrue(
                repository.recordFailure(
                        USER_ID,
                        clientIp
                )
        );

        assertTrue(
                repository.isBlocked(
                        USER_ID,
                        clientIp
                )
        );
    }

    @Test
    void blocksAfterTwentyFailuresForIp() {
        for (long userId = 20001L; userId <= 20020L; userId++) {
            userIds.add(userId);

            boolean blocked =
                    repository.recordFailure(
                            userId,
                            clientIp
                    );

            if (userId < 20020L) {
                assertFalse(blocked);
            } else {
                assertTrue(blocked);
            }
        }

        assertTrue(
                repository.isBlocked(
                        20020L,
                        clientIp
                )
        );
    }

    @Test
    void clearsUserFailuresAfterSuccessfulPasswordChange() {
        for (int attempt = 0; attempt < 4; attempt++) {
            assertFalse(
                    repository.recordFailure(
                            USER_ID,
                            clientIp
                    )
            );
        }

        repository.clearUserFailures(USER_ID);

        assertFalse(
                repository.isBlocked(
                        USER_ID,
                        clientIp
                )
        );
    }
}