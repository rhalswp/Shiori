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
import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
@Transactional
class EmotionStatsTest {

    @Autowired
    private BookEmotionStatsService service;
    @Autowired
    private BookEmotionRepository scoreRepository;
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
    void recalculatesNewAndExistingEmotionRatios() {
        List<Emotion> emotions = emotionRepository.findAllByOrderByDisplayOrderAsc();
        assertTrue(emotions.size() >= 2);
        Book book = createBook();
        Long bookId = book.getId();
        Long firstEmotionId = emotions.get(0).getId();
        Long secondEmotionId = emotions.get(1).getId();

        publish(createUser(), book, emotions.get(0));
        service.refresh(book);
        entityManager.flush();
        BookEmotion first = scoreRepository.findById(
                new BookEmotionId(bookId, firstEmotionId)).orElseThrow();
        assertEquals(new BigDecimal("1.000"), first.getReviewRatio());
        assertEquals(1, first.getReviewSample());

        publish(createUser(), book, emotions.get(1));
        service.refresh(book);
        entityManager.flush();
        entityManager.clear();

        BookEmotion updatedFirst = scoreRepository.findById(
                new BookEmotionId(bookId, firstEmotionId)).orElseThrow();
        BookEmotion second = scoreRepository.findById(
                new BookEmotionId(bookId, secondEmotionId)).orElseThrow();
        assertEquals(new BigDecimal("0.500"), updatedFirst.getReviewRatio());
        assertEquals(new BigDecimal("0.500"), second.getReviewRatio());
        assertEquals(new BigDecimal("0.500"), updatedFirst.getMergedScore());
        assertEquals(2, updatedFirst.getReviewSample());
        assertEquals(2, second.getReviewSample());
        assertEquals(2, scoreRepository.findByBook_Id(bookId).size());
    }

    private void publish(User user, Book book, Emotion emotion) {
        Review review = Review.draft(user);
        review.writeDraft(
                book, "감정 집계 리뷰", "본문", (short) 8,
                Set.of(emotion), Set.of(), null
        );
        reviewRepository.saveAndFlush(review);
        review.publish(OffsetDateTime.now());
    }

    private User createUser() {
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        return userRepository.saveAndFlush(User.createLocal(
                "emotion-stats-" + suffix + "@example.com", "encoded-password",
                "emo-" + suffix, (short) 2000, Gender.NONE, 5
        ));
    }

    private Book createBook() {
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        return bookRepository.saveAndFlush(Book.create(
                "978" + suffix, "감정 집계 도서", "작가", null, null, null, null,
                genreRepository.findAll().getFirst()
        ));
    }
}
