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

import java.util.List;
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
class ReviewImageConcurrencyTest {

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
    void onlyOneRequestAttachesImage() throws Exception {
        Fixture fixture = createFixture();

        CountDownLatch firstLocked =
                new CountDownLatch(1);
        CountDownLatch releaseFirst =
                new CountDownLatch(1);
        CountDownLatch secondStarted =
                new CountDownLatch(1);

        ExecutorService executor =
                Executors.newFixedThreadPool(2);

        try {
            Future<?> firstRequest = executor.submit(() ->
                    transactionTemplate.executeWithoutResult(status -> {
                        ReviewImage image =
                                imageRepository
                                        .findAvailableForUpdate(
                                                Set.of(fixture.imageId()),
                                                fixture.userId()
                                        )
                                        .getFirst();

                        Review review = reviewRepository
                                .findById(fixture.firstReviewId())
                                .orElseThrow();

                        image.attachTo(review, 0, true);
                        firstLocked.countDown();
                        await(releaseFirst);
                    })
            );

            assertTrue(
                    firstLocked.await(
                            5,
                            TimeUnit.SECONDS
                    )
            );

            Future<Boolean> secondRequest =
                    executor.submit(() ->
                            transactionTemplate.execute(status -> {
                                secondStarted.countDown();

                                return imageRepository
                                        .findAvailableForUpdate(
                                                Set.of(fixture.imageId()),
                                                fixture.userId()
                                        )
                                        .isEmpty();
                            })
                    );

            assertTrue(
                    secondStarted.await(
                            5,
                            TimeUnit.SECONDS
                    )
            );

            Thread.sleep(200);
            assertFalse(secondRequest.isDone());

            releaseFirst.countDown();

            firstRequest.get(5, TimeUnit.SECONDS);
            assertTrue(
                    secondRequest.get(
                            5,
                            TimeUnit.SECONDS
                    )
            );
        } finally {
            releaseFirst.countDown();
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
                            "image-lock-" + suffix + "@example.com",
                            "encoded-password",
                            "image-lock-" + suffix,
                            (short) 2000,
                            Gender.NONE,
                            5
                    )
            );

            Review firstReview = reviewRepository.save(
                    Review.draft(user)
            );
            Review secondReview = reviewRepository.save(
                    Review.draft(user)
            );

            ReviewImage image = imageRepository.save(
                    ReviewImage.uploaded(
                            user,
                            "https://s3.example/reviews/"
                                    + suffix + ".jpg"
                    )
            );

            imageRepository.flush();

            return new Fixture(
                    user.getId(),
                    firstReview.getId(),
                    secondReview.getId(),
                    image.getId()
            );
        });
    }

    private void deleteFixture(Fixture fixture) {
        transactionTemplate.executeWithoutResult(status -> {
            imageRepository.deleteById(fixture.imageId());
            imageRepository.flush();

            reviewRepository.deleteAllById(
                    List.of(
                            fixture.firstReviewId(),
                            fixture.secondReviewId()
                    )
            );
            reviewRepository.flush();

            userRepository.deleteById(fixture.userId());
            userRepository.flush();
        });
    }

    private void await(CountDownLatch latch) {
        try {
            if (!latch.await(5, TimeUnit.SECONDS)) {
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
            Long firstReviewId,
            Long secondReviewId,
            Long imageId
    ) {
    }
}