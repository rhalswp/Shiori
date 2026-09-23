package com.shiori.user;

import com.shiori.user.entity.Gender;
import com.shiori.user.entity.User;
import com.shiori.user.repository.UserRepository;
import jakarta.persistence.OptimisticLockException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
class UserProfileOptimisticLockTest {

    @Autowired
    private PlatformTransactionManager transactionManager;

    @Autowired
    private UserRepository userRepository;

    private TransactionTemplate transactionTemplate;
    private ExecutorService executorService;
    private Long userId;

    @BeforeEach
    void setUp() {
        transactionTemplate =
                new TransactionTemplate(transactionManager);

        executorService =
                Executors.newFixedThreadPool(2);

        userId = transactionTemplate.execute(status -> {
            String suffix = UUID.randomUUID()
                    .toString()
                    .replace("-", "")
                    .substring(0, 8);

            User user = User.createLocal(
                    "profile-lock-" + suffix + "@example.com",
                    "encoded-password",
                    "reader" + suffix,
                    (short) 2000,
                    Gender.NONE,
                    10
            );

            return userRepository.saveAndFlush(user).getId();
        });
    }

    @AfterEach
    void tearDown() {
        if (userId != null) {
            transactionTemplate.executeWithoutResult(status ->
                    userRepository.deleteById(userId)
            );
        }

        executorService.shutdownNow();
    }

    @Test
    void rejectsOneOfTwoConcurrentProfileUpdates()
            throws Exception {

        CountDownLatch loadedByBothTransactions =
                new CountDownLatch(2);

        CountDownLatch startUpdates =
                new CountDownLatch(1);

        Future<Void> firstUpdate =
                executorService.submit(() ->
                        updateProfile(
                                "profileReaderA",
                                loadedByBothTransactions,
                                startUpdates
                        )
                );

        Future<Void> secondUpdate =
                executorService.submit(() ->
                        updateProfile(
                                "profileReaderB",
                                loadedByBothTransactions,
                                startUpdates
                        )
                );

        boolean bothLoaded =
                loadedByBothTransactions.await(
                        5,
                        TimeUnit.SECONDS
                );

        assertTrue(
                bothLoaded,
                "두 트랜잭션이 모두 같은 version을 읽어야 합니다."
        );

        startUpdates.countDown();

        int successCount = 0;
        int optimisticLockFailureCount = 0;

        for (Future<Void> future :
                List.of(firstUpdate, secondUpdate)) {
            try {
                future.get();
                successCount++;
            } catch (Exception exception) {
                if (containsOptimisticLockException(exception)) {
                    optimisticLockFailureCount++;
                } else {
                    throw exception;
                }
            }
        }

        assertEquals(1, successCount);
        assertEquals(1, optimisticLockFailureCount);

        User savedUser = transactionTemplate.execute(
                status -> userRepository
                        .findByIdAndDeletedAtIsNull(userId)
                        .orElseThrow()
        );

        assertTrue(
                Set.of(
                        "profileReaderA",
                        "profileReaderB"
                ).contains(savedUser.getNickname())
        );
    }

    private Void updateProfile(
            String nickname,
            CountDownLatch loadedByBothTransactions,
            CountDownLatch startUpdates
    ) {
        return transactionTemplate.execute(status -> {
            User user = userRepository
                    .findByIdAndDeletedAtIsNull(userId)
                    .orElseThrow();

            loadedByBothTransactions.countDown();
            await(startUpdates);

            user.updateProfile(
                    nickname,
                    null,
                    null
            );

            userRepository.flush();

            return null;
        });
    }

    private void await(CountDownLatch latch) {
        try {
            latch.await();
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException(exception);
        }
    }

    private boolean containsOptimisticLockException(
            Throwable throwable
    ) {
        Throwable current = throwable;

        while (current != null) {
            if (current instanceof OptimisticLockException
                    || current instanceof OptimisticLockingFailureException
                    || current instanceof ObjectOptimisticLockingFailureException) {
                return true;
            }

            current = current.getCause();
        }

        return false;
    }
}