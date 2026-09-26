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
import com.shiori.user.repository.UserRepository;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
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

        Review firstReview = createReview(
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
}