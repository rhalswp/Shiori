package com.shiori.review.service;

import com.shiori.review.entity.Review;
import com.shiori.review.entity.ReviewImage;
import com.shiori.review.repository.ReviewImageRepository;
import com.shiori.review.repository.ReviewRepository;
import com.shiori.user.entity.Gender;
import com.shiori.user.entity.User;
import com.shiori.user.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
class ReviewImageDeleteConcurrencyTest {

    @Autowired
    private ReviewImageRepository imageRepository;

    @Autowired
    private ReviewRepository reviewRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PlatformTransactionManager transactionManager;

    private TransactionTemplate transactionTemplate;

    @BeforeEach
    void setUp() {
        transactionTemplate =
                new TransactionTemplate(transactionManager);
    }

    @Test
    void deleteWinsOverAttach() throws Exception {
        Fixture fixture = createFixture();

        CountDownLatch deleteLocked =
                new CountDownLatch(1);
        CountDownLatch releaseDelete =
                new CountDownLatch(1);
        CountDownLatch attachStarted =
                new CountDownLatch(1);

        ExecutorService executor =
                Executors.newFixedThreadPool(2);

        try {
            Future<?> deleteRequest = executor.submit(() ->
                    transactionTemplate.executeWithoutResult(status -> {
                        ReviewImage image = imageRepository
                                .findForDelete(
                                        fixture.imageId()
                                )
                                .orElseThrow();

                        imageRepository.delete(image);
                        imageRepository.flush();

                        deleteLocked.countDown();
                        await(releaseDelete);
                    })
            );

            assertTrue(
                    deleteLocked.await(
                            5,
                            TimeUnit.SECONDS
                    )
            );

            Future<Boolean> attachRequest =
                    executor.submit(() ->
                            transactionTemplate.execute(status -> {
                                attachStarted.countDown();

                                return imageRepository
                                        .findAvailableForUpdate(
                                                Set.of(
                                                        fixture.imageId()
                                                ),
                                                fixture.userId()
                                        )
                                        .isEmpty();
                            })
                    );

            assertTrue(
                    attachStarted.await(
                            5,
                            TimeUnit.SECONDS
                    )
            );

            Thread.sleep(200);
            assertFalse(attachRequest.isDone());

            releaseDelete.countDown();

            deleteRequest.get(
                    5,
                    TimeUnit.SECONDS
            );

            assertTrue(
                    attachRequest.get(
                            5,
                            TimeUnit.SECONDS
                    )
            );
        } finally {
            releaseDelete.countDown();
            executor.shutdownNow();
            deleteFixture(fixture);
        }
    }

    private Fixture createFixture() {
        return transactionTemplate.execute(status -> {
            String suffix = UUID.randomUUID()
                    .toString()
                    .substring(0, 8);

            User user = userRepository.save(
                    User.createLocal(
                            "image-delete-"
                                    + suffix
                                    + "@example.com",
                            "encoded-password",
                            "delete-" + suffix,
                            (short) 2000,
                            Gender.NONE,
                            5
                    )
            );

            Review review = reviewRepository.save(
                    Review.draft(user)
            );

            ReviewImage image = imageRepository.save(
                    ReviewImage.uploaded(
                            user,
                            "https://s3.example/reviews/"
                                    + suffix
                                    + ".jpg"
                    )
            );

            imageRepository.flush();

            return new Fixture(
                    user.getId(),
                    review.getId(),
                    image.getId()
            );
        });
    }

    private void deleteFixture(Fixture fixture) {
        transactionTemplate.executeWithoutResult(status -> {
            if (imageRepository.existsById(
                    fixture.imageId()
            )) {
                imageRepository.deleteById(
                        fixture.imageId()
                );
                imageRepository.flush();
            }

            reviewRepository.deleteById(
                    fixture.reviewId()
            );
            reviewRepository.flush();

            userRepository.deleteById(
                    fixture.userId()
            );
            userRepository.flush();
        });
    }

    private void await(CountDownLatch latch) {
        try {
            if (!latch.await(
                    5,
                    TimeUnit.SECONDS
            )) {
                throw new IllegalStateException(
                        "동시성 테스트 대기 시간이 초과됐습니다."
                );
            }
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException(exception);
        }
    }

    private record Fixture(
            Long userId,
            Long reviewId,
            Long imageId
    ) {
    }
}