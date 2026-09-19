package com.shiori.auth.repository;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.redis.test.autoconfigure.DataRedisTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.redis.core.StringRedisTemplate;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DataRedisTest
@Import(EmailVerificationRepository.class)
class EmailVerificationRepositoryTest {

    private static final String FIRST_CODE = "123456";
    private static final String SECOND_CODE = "654321";

    private final EmailVerificationRepository repository;
    private final StringRedisTemplate redisTemplate;

    private String email;
    private String clientIp;

    @Autowired
    EmailVerificationRepositoryTest(
            EmailVerificationRepository repository,
            StringRedisTemplate redisTemplate
    ) {
        this.repository = repository;
        this.redisTemplate = redisTemplate;
    }

    @BeforeEach
    void setUp() {
        String suffix = UUID.randomUUID().toString();

        email = "redis-test-" + suffix + "@example.com";
        clientIp = "test-ip-" + suffix;
    }

    @AfterEach
    void cleanUp() {
        redisTemplate.delete(
                List.of(
                        "email:code:" + email,
                        "email:verified:" + email,
                        "email:cooldown:" + email,
                        "email:verify:failure:email:" + email,
                        "email:verify:failure:ip:" + clientIp
                )
        );
    }

    @Test
    void acceptsOnlyOneConcurrentCode() throws Exception {
        ExecutorService executor =
                Executors.newFixedThreadPool(2);

        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch start = new CountDownLatch(1);

        try {
            Future<SaveResult> first = executor.submit(
                    () -> saveAfterSignal(
                            FIRST_CODE,
                            ready,
                            start
                    )
            );

            Future<SaveResult> second = executor.submit(
                    () -> saveAfterSignal(
                            SECOND_CODE,
                            ready,
                            start
                    )
            );

            assertTrue(
                    ready.await(2, TimeUnit.SECONDS)
            );

            start.countDown();

            SaveResult firstResult =
                    first.get(2, TimeUnit.SECONDS);
            SaveResult secondResult =
                    second.get(2, TimeUnit.SECONDS);

            int successCount =
                    (firstResult.saved() ? 1 : 0)
                            + (secondResult.saved() ? 1 : 0);

            String savedCode = firstResult.saved()
                    ? firstResult.code()
                    : secondResult.code();

            assertAll(
                    () -> assertEquals(1, successCount),
                    () -> assertEquals(
                            EmailVerificationResult.SUCCESS,
                            repository.verifyCode(
                                    email,
                                    savedCode,
                                    clientIp
                            )
                    )
            );
        } finally {
            executor.shutdownNow();
        }
    }

    @Test
    void keepsNewCodeWhenOldRequestRollsBack() {
        assertTrue(
                repository.trySaveCode(
                        email,
                        FIRST_CODE
                )
        );

        redisTemplate.opsForValue().set(
                "email:code:" + email,
                SECOND_CODE
        );
        redisTemplate.opsForValue().set(
                "email:cooldown:" + email,
                SECOND_CODE
        );

        repository.rollbackCode(email, FIRST_CODE);

        assertAll(
                () -> assertEquals(
                        SECOND_CODE,
                        redisTemplate.opsForValue().get(
                                "email:code:" + email
                        )
                ),
                () -> assertEquals(
                        SECOND_CODE,
                        redisTemplate.opsForValue().get(
                                "email:cooldown:" + email
                        )
                )
        );
    }

    @Test
    void blocksAfterFiveInvalidCodes() {
        assertTrue(
                repository.trySaveCode(
                        email,
                        FIRST_CODE
                )
        );

        for (int attempt = 1; attempt < 5; attempt++) {
            assertEquals(
                    EmailVerificationResult.INVALID,
                    repository.verifyCode(
                            email,
                            SECOND_CODE,
                            clientIp
                    )
            );
        }

        assertEquals(
                EmailVerificationResult.BLOCKED,
                repository.verifyCode(
                        email,
                        SECOND_CODE,
                        clientIp
                )
        );

        assertAll(
                () -> assertNull(
                        redisTemplate.opsForValue().get(
                                "email:code:" + email
                        )
                ),
                () -> assertEquals(
                        EmailVerificationResult.BLOCKED,
                        repository.verifyCode(
                                email,
                                FIRST_CODE,
                                clientIp
                        )
                )
        );
    }

    private SaveResult saveAfterSignal(
            String code,
            CountDownLatch ready,
            CountDownLatch start
    ) throws InterruptedException {
        ready.countDown();

        if (!start.await(2, TimeUnit.SECONDS)) {
            throw new IllegalStateException(
                    "동시 실행을 시작하지 못했습니다."
            );
        }

        return new SaveResult(
                code,
                repository.trySaveCode(email, code)
        );
    }

    private record SaveResult(
            String code,
            boolean saved
    ) {
    }
}