package com.shiori.review.repository;

import com.shiori.book.entity.Book;
import com.shiori.book.repository.BookRepository;
import com.shiori.emotion.entity.Emotion;
import com.shiori.emotion.repository.EmotionRepository;
import com.shiori.genre.repository.GenreRepository;
import com.shiori.review.entity.Review;
import com.shiori.review.entity.ReviewStatus;
import com.shiori.user.entity.Gender;
import com.shiori.user.entity.User;
import com.shiori.user.repository.UserRepository;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;

@SpringBootTest
@Transactional
class ReviewEmotionStatsRepositoryTest {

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
    void excludesDeletedReviews() {
        Emotion emotion = emotionRepository
                .findAllByOrderByDisplayOrderAsc()
                .getFirst();

        Book book = createBook();

        createPublishedReview(
                createUser(),
                book,
                emotion,
                false
        );

        createPublishedReview(
                createUser(),
                book,
                emotion,
                true
        );

        entityManager.flush();
        entityManager.clear();

        long reviewCount = reviewRepository
                .countByBook_IdAndStatusAndDeletedAtIsNull(
                        book.getId(),
                        ReviewStatus.PUBLISHED
                );

        List<ReviewRepository.EmotionCount> counts =
                reviewRepository.countEmotions(
                        book.getId(),
                        ReviewStatus.PUBLISHED
                );

        assertEquals(1L, reviewCount);
        assertEquals(1, counts.size());
        assertEquals(
                emotion.getId(),
                counts.getFirst().getEmotionId()
        );
        assertEquals(
                1L,
                counts.getFirst().getPickedCount()
        );
    }

    private void createPublishedReview(
            User user,
            Book book,
            Emotion emotion,
            boolean deleted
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

        if (deleted) {
            review.delete(
                    OffsetDateTime.now(ZoneOffset.UTC)
            );
        }

        reviewRepository.save(review);
    }

    private User createUser() {
        String suffix = UUID.randomUUID()
                .toString()
                .substring(0, 8);

        return userRepository.save(
                User.createLocal(
                        "emotion-" + suffix + "@example.com",
                        "encoded-password",
                        "emotion-" + suffix,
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
                        "감정 집계 도서",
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