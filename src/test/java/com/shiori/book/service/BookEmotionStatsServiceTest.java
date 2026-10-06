package com.shiori.book.service;

import com.shiori.book.entity.Book;
import com.shiori.book.entity.BookEmotion;
import com.shiori.book.entity.BookEmotionId;
import com.shiori.book.repository.BookEmotionRepository;
import com.shiori.book.repository.BookRepository;
import com.shiori.emotion.entity.Emotion;
import com.shiori.emotion.repository.EmotionRepository;
import com.shiori.genre.repository.GenreRepository;
import com.shiori.review.entity.Review;
import com.shiori.review.repository.ReviewRepository;
import com.shiori.user.entity.Gender;
import com.shiori.user.entity.User;
import com.shiori.user.entity.UserRole;
import com.shiori.user.repository.UserRepository;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;

@SpringBootTest
@Transactional
class BookEmotionStatsServiceTest {

    @Autowired
    private BookEmotionStatsService service;

    @Autowired
    private BookEmotionRepository emotionStatsRepository;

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
    private EntityManager entityManager;

    @Test
    void excludesDeletedReview() {
        List<Emotion> emotions = emotionRepository
                .findAllByOrderByDisplayOrderAsc();

        Emotion firstEmotion = emotions.get(0);
        Emotion secondEmotion = emotions.get(1);

        Book book = createBook();

        createReview(
                createUser(),
                book,
                firstEmotion
        );

        Review secondReview = createReview(
                createUser(),
                book,
                secondEmotion
        );

        service.refresh(book);
        entityManager.flush();

        assertScore(
                book.getId(),
                firstEmotion.getId(),
                new BigDecimal("0.500"),
                2
        );

        assertScore(
                book.getId(),
                secondEmotion.getId(),
                new BigDecimal("0.500"),
                2
        );

        secondReview.delete(
                OffsetDateTime.now(ZoneOffset.UTC)
        );

        service.refresh(book);
        entityManager.flush();
        entityManager.clear();

        assertScore(
                book.getId(),
                firstEmotion.getId(),
                new BigDecimal("1.000"),
                1
        );

        assertScore(
                book.getId(),
                secondEmotion.getId(),
                new BigDecimal("0.000"),
                1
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
                "감정 집계 리뷰",
                "본문",
                (short) 8,
                Set.of(emotion),
                Set.of(),
                null
        );

        review.publish(
                OffsetDateTime.now(ZoneOffset.UTC)
        );

        return reviewRepository.save(review);
    }

    private void assertScore(
            Long bookId,
            Long emotionId,
            BigDecimal ratio,
            int sample
    ) {
        BookEmotion score = emotionStatsRepository
                .findById(
                        new BookEmotionId(
                                bookId,
                                emotionId
                        )
                )
                .orElseThrow();

        assertEquals(
                ratio,
                score.getReviewRatio()
        );

        assertEquals(
                sample,
                score.getReviewSample()
        );
    }

    private User createUser() {
        String suffix = UUID.randomUUID()
                .toString()
                .substring(0, 8);

        return userRepository.save(
                User.createLocal(
                        "score-" + suffix + "@example.com",
                        "encoded-password",
                        "score-" + suffix,
                        (short) 2000,
                        Gender.NONE,
                        5
                )
        );
    }

    private Book createBook() {
        String suffix = UUID.randomUUID()
                .toString()
                .substring(0, 8);

        return bookRepository.save(
                Book.create(
                        "978" + suffix,
                        "감정 점수 도서",
                        "작가",
                        null,
                        null,
                        null,
                        null,
                        genreRepository
                                .findAll()
                                .getFirst()
                )
        );
    }

    @Test
    void excludesAiReviewFromUserSampleAndEmotionCounts() {
        List<Emotion> emotions = emotionRepository
                .findAllByOrderByDisplayOrderAsc();

        Emotion userEmotion = emotions.get(0);
        Emotion aiEmotion = emotions.get(1);
        Book book = createBook();

        for (int i = 0; i < 5; i++) {
            createReview(createUser(), book, userEmotion);
        }

        User aiUser = createUser();
        ReflectionTestUtils.setField(
                aiUser,
                "role",
                UserRole.AI
        );
        createReview(aiUser, book, aiEmotion);

        BookEmotion userScore = BookEmotion.create(
                book,
                userEmotion
        );
        userScore.updateAiScore(new BigDecimal("0.200"));
        emotionStatsRepository.save(userScore);

        BookEmotion aiScore = BookEmotion.create(
                book,
                aiEmotion
        );
        aiScore.updateAiScore(new BigDecimal("0.800"));
        emotionStatsRepository.save(aiScore);

        service.refresh(book);
        entityManager.flush();
        entityManager.clear();

        assertScore(
                book.getId(),
                userEmotion.getId(),
                new BigDecimal("1.000"),
                5
        );
        assertScore(
                book.getId(),
                aiEmotion.getId(),
                new BigDecimal("0.000"),
                5
        );

        BookEmotion savedUserScore = emotionStatsRepository
                .findById(new BookEmotionId(
                        book.getId(),
                        userEmotion.getId()
                ))
                .orElseThrow();

        BookEmotion savedAiScore = emotionStatsRepository
                .findById(new BookEmotionId(
                        book.getId(),
                        aiEmotion.getId()
                ))
                .orElseThrow();

        assertEquals(
                new BigDecimal("0.600"),
                savedUserScore.getMergedScore()
        );
        assertEquals(
                new BigDecimal("0.400"),
                savedAiScore.getMergedScore()
        );
    }

    @Test
    void retainsAiScoreWithZeroUserReviews() {
        Emotion emotion = emotionRepository
                .findAllByOrderByDisplayOrderAsc()
                .getFirst();

        Book book = createBook();

        User aiUser = createUser();
        ReflectionTestUtils.setField(
                aiUser,
                "role",
                UserRole.AI
        );
        createReview(aiUser, book, emotion);

        BookEmotion score = BookEmotion.create(book, emotion);
        score.updateAiScore(new BigDecimal("0.800"));
        emotionStatsRepository.save(score);

        service.refresh(book);
        entityManager.flush();
        entityManager.clear();

        assertScore(
                book.getId(),
                emotion.getId(),
                new BigDecimal("0.000"),
                0
        );

        BookEmotion saved = emotionStatsRepository
                .findById(new BookEmotionId(
                        book.getId(),
                        emotion.getId()
                ))
                .orElseThrow();

        assertEquals(
                new BigDecimal("0.800"),
                saved.getMergedScore()
        );
    }

    @Test
    void createsAiScoreAndUsesCurrentUserReviews() {
        Emotion emotion = emotionRepository
                .findAllByOrderByDisplayOrderAsc()
                .getFirst();

        Book book = createBook();

        for (int i = 0; i < 5; i++) {
            createReview(createUser(), book, emotion);
        }

        service.applyAiScores(
                book,
                Map.of(
                        emotion.getId(),
                        new BigDecimal("0.200")
                )
        );

        entityManager.flush();
        entityManager.clear();

        BookEmotion saved = emotionStatsRepository
                .findById(new BookEmotionId(
                        book.getId(),
                        emotion.getId()
                ))
                .orElseThrow();

        assertEquals(new BigDecimal("0.200"), saved.getAiScore());
        assertEquals(new BigDecimal("1.000"), saved.getReviewRatio());
        assertEquals(5, saved.getReviewSample());
        assertEquals(new BigDecimal("0.600"), saved.getMergedScore());
    }

    @Test
    void updatesExistingAiScoreWithoutCreatingDuplicateRow() {
        Emotion emotion = emotionRepository
                .findAllByOrderByDisplayOrderAsc()
                .getFirst();

        Book book = createBook();

        BookEmotion existing = BookEmotion.create(book, emotion);
        existing.updateAiScore(new BigDecimal("0.200"));
        emotionStatsRepository.save(existing);

        service.applyAiScores(
                book,
                Map.of(
                        emotion.getId(),
                        new BigDecimal("0.800")
                )
        );

        entityManager.flush();
        entityManager.clear();

        var scores = emotionStatsRepository.findByBook_Id(
                book.getId()
        );

        assertEquals(1, scores.size());

        BookEmotion saved = scores.getFirst();

        assertEquals(new BigDecimal("0.800"), saved.getAiScore());
        assertEquals(new BigDecimal("0.000"), saved.getReviewRatio());
        assertEquals(0, saved.getReviewSample());
        assertEquals(new BigDecimal("0.800"), saved.getMergedScore());
    }
}