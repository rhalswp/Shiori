package com.shiori.book.service;

import com.shiori.book.entity.Book;
import com.shiori.book.entity.BookEmotion;
import com.shiori.book.entity.BookEmotionId;
import com.shiori.book.repository.BookEmotionRepository;
import com.shiori.book.repository.BookRepository;
import com.shiori.emotion.entity.Emotion;
import com.shiori.emotion.repository.EmotionRepository;
import com.shiori.genre.entity.Genre;
import com.shiori.genre.repository.GenreRepository;
import com.shiori.review.entity.Review;
import com.shiori.review.repository.ReviewRepository;
import com.shiori.user.entity.Gender;
import com.shiori.user.entity.User;
import com.shiori.user.repository.UserRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.support.TransactionTemplate;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
class BookEmotionStatsConcurrencyTest {

    @Autowired
    private BookEmotionStatsService statsService;

    @Autowired
    private BookEmotionRepository statsRepository;

    @Autowired
    private ReviewRepository reviewRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private BookRepository bookRepository;

    @Autowired
    private EmotionRepository emotionRepository;

    @Autowired
    private GenreRepository genreRepository;

    @Autowired
    private TransactionTemplate transactionTemplate;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private Long bookId;
    private List<Long> reviewIds = List.of();
    private List<Long> userIds = List.of();

    @AfterEach
    void cleanUp() {
        if (reviewIds.size() == 2) {
            jdbcTemplate.update(
                    """
                    DELETE FROM review_emotions
                    WHERE review_id IN (?, ?)
                    """,
                    reviewIds.get(0),
                    reviewIds.get(1)
            );

            jdbcTemplate.update(
                    """
                    DELETE FROM reviews
                    WHERE id IN (?, ?)
                    """,
                    reviewIds.get(0),
                    reviewIds.get(1)
            );
        }

        if (bookId != null) {
            jdbcTemplate.update(
                    """
                    DELETE FROM book_emotions
                    WHERE book_id = ?
                    """,
                    bookId
            );
        }

        if (userIds.size() == 2) {
            jdbcTemplate.update(
                    """
                    DELETE FROM users
                    WHERE id IN (?, ?)
                    """,
                    userIds.get(0),
                    userIds.get(1)
            );
        }

        if (bookId != null) {
            jdbcTemplate.update(
                    """
                    DELETE FROM books
                    WHERE id = ?
                    """,
                    bookId
            );
        }
    }

    @Test
    void refreshesConcurrentChanges()
            throws Exception {
        Fixture fixture = createFixture();

        ExecutorService executor =
                Executors.newFixedThreadPool(2);

        CountDownLatch ready =
                new CountDownLatch(2);

        CountDownLatch start =
                new CountDownLatch(1);

        try {
            Future<?> first = executor.submit(
                    () -> updateEmotion(
                            fixture.firstReviewId(),
                            fixture.secondEmotionId(),
                            ready,
                            start
                    )
            );

            Future<?> second = executor.submit(
                    () -> updateEmotion(
                            fixture.secondReviewId(),
                            fixture.thirdEmotionId(),
                            ready,
                            start
                    )
            );

            assertTrue(
                    ready.await(
                            2,
                            TimeUnit.SECONDS
                    )
            );

            start.countDown();

            first.get(10, TimeUnit.SECONDS);
            second.get(10, TimeUnit.SECONDS);

            assertScore(
                    fixture.secondEmotionId(),
                    new BigDecimal("0.500"),
                    2
            );

            assertScore(
                    fixture.thirdEmotionId(),
                    new BigDecimal("0.500"),
                    2
            );
        } finally {
            executor.shutdownNow();
        }
    }

    private Fixture createFixture() {
        return transactionTemplate.execute(status -> {
            List<Emotion> emotions =
                    emotionRepository
                            .findAllByOrderByDisplayOrderAsc();

            Emotion firstEmotion = emotions.get(0);
            Emotion secondEmotion = emotions.get(1);
            Emotion thirdEmotion = emotions.get(2);

            Genre genre = genreRepository
                    .findAll()
                    .getFirst();

            String suffix = UUID.randomUUID()
                    .toString()
                    .replace("-", "")
                    .substring(0, 8);

            Book book = bookRepository.saveAndFlush(
                    Book.create(
                            "emotion-" + suffix,
                            "감정 동시 수정 도서",
                            "작가",
                            null,
                            null,
                            null,
                            null,
                            genre
                    )
            );

            User firstUser = createUser(
                    "first-" + suffix
            );

            User secondUser = createUser(
                    "second-" + suffix
            );

            Review firstReview = createReview(
                    firstUser,
                    book,
                    firstEmotion
            );

            Review secondReview = createReview(
                    secondUser,
                    book,
                    firstEmotion
            );

            bookId = book.getId();
            reviewIds = List.of(
                    firstReview.getId(),
                    secondReview.getId()
            );
            userIds = List.of(
                    firstUser.getId(),
                    secondUser.getId()
            );

            return new Fixture(
                    firstReview.getId(),
                    secondReview.getId(),
                    secondEmotion.getId(),
                    thirdEmotion.getId()
            );
        });
    }

    private User createUser(String value) {
        return userRepository.saveAndFlush(
                User.createLocal(
                        value + "@example.com",
                        "encoded-password",
                        value,
                        (short) 2000,
                        Gender.NONE,
                        5
                )
        );
    }

    private Review createReview(
            User user,
            Book book,
            Emotion emotion
    ) {
        Review review = Review.draft(user);

        review.writeDraft(
                book,
                "감정 동시 수정 리뷰",
                "감정 동시 수정을 검증합니다.",
                (short) 8,
                Set.of(emotion),
                Set.of(),
                null
        );

        review.publish(
                OffsetDateTime.now(ZoneOffset.UTC)
        );

        return reviewRepository.saveAndFlush(review);
    }

    private void updateEmotion(
            Long reviewId,
            Long emotionId,
            CountDownLatch ready,
            CountDownLatch start
    ) {
        ready.countDown();

        try {
            start.await();
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException(exception);
        }

        transactionTemplate.executeWithoutResult(status -> {
            Review review = reviewRepository
                    .findByIdForUpdate(reviewId)
                    .orElseThrow();

            Emotion emotion = emotionRepository
                    .findById(emotionId)
                    .orElseThrow();

            review.updatePublished(
                    review.getTitle(),
                    review.getContent(),
                    review.getRating(),
                    Set.of(emotion),
                    review.getHashtags()
            );

            statsService.refresh(
                    review.getBook()
            );
        });
    }

    private void assertScore(
            Long emotionId,
            BigDecimal ratio,
            int sample
    ) {
        BookEmotion score = statsRepository
                .findById(
                        new BookEmotionId(
                                bookId,
                                emotionId
                        )
                )
                .orElseThrow();

        assertAll(
                () -> assertEquals(
                        ratio,
                        score.getReviewRatio()
                ),
                () -> assertEquals(
                        sample,
                        score.getReviewSample()
                )
        );
    }

    private record Fixture(
            Long firstReviewId,
            Long secondReviewId,
            Long secondEmotionId,
            Long thirdEmotionId
    ) {
    }
}