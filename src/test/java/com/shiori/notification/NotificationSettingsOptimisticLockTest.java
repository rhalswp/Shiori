package com.shiori.notification;

import com.shiori.notification.entity.NotificationSettings;
import com.shiori.notification.repository.NotificationSettingsRepository;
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

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
class NotificationSettingsOptimisticLockTest {

    @Autowired
    private PlatformTransactionManager transactionManager;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private NotificationSettingsRepository
            notificationSettingsRepository;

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
            String suffix =
                    UUID.randomUUID()
                            .toString()
                            .replace("-", "")
                            .substring(0, 8);

            User user = User.createLocal(
                    "lock-" + suffix + "@example.com",
                    "encoded-password",
                    "reader" + suffix,
                    (short) 2000,
                    Gender.NONE,
                    10
            );

            User savedUser =
                    userRepository.saveAndFlush(user);

            NotificationSettings settings =
                    NotificationSettings.createDefault(
                            savedUser
                    );

            notificationSettingsRepository.saveAndFlush(
                    settings
            );

            return savedUser.getId();
        });
    }

    @AfterEach
    void tearDown() {
        if (userId != null) {
            transactionTemplate.executeWithoutResult(
                    status -> {
                        notificationSettingsRepository
                                .deleteById(userId);

                        userRepository.deleteById(userId);
                    }
            );
        }

        executorService.shutdownNow();
    }

    @Test
    void rejectsOneOfTwoConcurrentUpdates() throws Exception {
        CountDownLatch loadedByBothTransactions =
                new CountDownLatch(2);

        CountDownLatch startUpdates =
                new CountDownLatch(1);

        Future<Void> firstUpdate =
                executorService.submit(() ->
                        updateLikeSetting(
                                loadedByBothTransactions,
                                startUpdates
                        )
                );

        Future<Void> secondUpdate =
                executorService.submit(() ->
                        updateCommentSetting(
                                loadedByBothTransactions,
                                startUpdates
                        )
                );

        boolean bothLoaded =
                loadedByBothTransactions.await(
                        5,
                        TimeUnit.SECONDS
                );

        startUpdates.countDown();

        assertTrue(
                bothLoaded,
                "두 트랜잭션이 모두 같은 version을 읽어야 합니다."
        );

        List<Future<Void>> futures =
                List.of(firstUpdate, secondUpdate);

        int successCount = 0;
        int optimisticLockFailureCount = 0;

        for (Future<Void> future : futures) {
            try {
                future.get();
                successCount++;
            } catch (Exception exception) {
                if (containsOptimisticLockException(
                        exception
                )) {
                    optimisticLockFailureCount++;
                } else {
                    throw exception;
                }
            }
        }

        assertEquals(1, successCount);
        assertEquals(1, optimisticLockFailureCount);

        NotificationSettings settings =
                transactionTemplate.execute(
                        status ->
                                notificationSettingsRepository
                                        .findById(userId)
                                        .orElseThrow()
                );

        boolean onlyOneFieldChanged =
                settings.isLikeEnabled()
                        ^ settings.isCommentEnabled();

        assertTrue(onlyOneFieldChanged);
    }

    private Void updateLikeSetting(
            CountDownLatch loadedByBothTransactions,
            CountDownLatch startUpdates
    ) {
        transactionTemplate.executeWithoutResult(
                status -> {
                    NotificationSettings settings =
                            notificationSettingsRepository
                                    .findById(userId)
                                    .orElseThrow();

                    settings.update(
                            false,
                            null,
                            null,
                            null,
                            null
                    );

                    loadedByBothTransactions.countDown();
                    await(startUpdates);
                }
        );

        return null;
    }

    private Void updateCommentSetting(
            CountDownLatch loadedByBothTransactions,
            CountDownLatch startUpdates
    ) {
        transactionTemplate.executeWithoutResult(
                status -> {
                    NotificationSettings settings =
                            notificationSettingsRepository
                                    .findById(userId)
                                    .orElseThrow();

                    settings.update(
                            null,
                            false,
                            null,
                            null,
                            null
                    );

                    loadedByBothTransactions.countDown();
                    await(startUpdates);
                }
        );

        return null;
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
                    || current instanceof
                    OptimisticLockingFailureException
                    || current instanceof
                    ObjectOptimisticLockingFailureException) {
                return true;
            }

            current = current.getCause();
        }

        return false;
    }
}