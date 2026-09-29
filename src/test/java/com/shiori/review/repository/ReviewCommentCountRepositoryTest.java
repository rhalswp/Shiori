package com.shiori.review.repository;

import com.shiori.book.entity.Book;
import com.shiori.book.repository.BookRepository;
import com.shiori.emotion.entity.Emotion;
import com.shiori.emotion.repository.EmotionRepository;
import com.shiori.genre.entity.Genre;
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
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;

@SpringBootTest
@Transactional
class ReviewCommentCountRepositoryTest {

    @Autowired
    private ReviewRepository reviewRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private BookRepository bookRepository;

    @Autowired
    private GenreRepository genreRepository;

    @Autowired
    private EmotionRepository emotionRepository;

    @Autowired
    private EntityManager entityManager;

    @Test
    void incrementsCommentCount() {
        Review review = createPublishedReview();

        int updated =
                reviewRepository.incrementCommentCount(
                        review.getId(),
                        ReviewStatus.PUBLISHED
                );

        int count =
                reviewRepository.findCommentCount(
                                review.getId(),
                                ReviewStatus.PUBLISHED
                        )
                        .orElseThrow();

        assertEquals(1, updated);
        assertEquals(1, count);
    }

    @Test
    void rejectsDraftCountUpdate() {
        User user = saveUser("draft");
        Review draft = reviewRepository.save(
                Review.draft(user)
        );

        entityManager.flush();
        entityManager.clear();

        int updated =
                reviewRepository.incrementCommentCount(
                        draft.getId(),
                        ReviewStatus.PUBLISHED
                );

        assertEquals(0, updated);
    }

    private Review createPublishedReview() {
        User user = saveUser("published");

        Genre genre = genreRepository.findAll()
                .getFirst();

        Emotion emotion = emotionRepository.findAll()
                .getFirst();

        String suffix = UUID.randomUUID()
                .toString()
                .replace("-", "")
                .substring(0, 12);

        Book book = bookRepository.save(
                Book.create(
                        "978" + suffix,
                        "댓글 테스트 도서",
                        "테스트 저자",
                        "테스트 출판사",
                        null,
                        null,
                        null,
                        genre
                )
        );

        Review review = Review.draft(user);

        review.writeDraft(
                book,
                "댓글 테스트 리뷰",
                "댓글 수 증가 테스트 본문",
                (short) 8,
                Set.of(emotion),
                Set.of(),
                null
        );

        review.publish(
                OffsetDateTime.now(ZoneOffset.UTC)
        );

        Review saved = reviewRepository.save(review);

        entityManager.flush();
        entityManager.clear();

        return saved;
    }

    private User saveUser(String prefix) {
        String suffix = UUID.randomUUID()
                .toString()
                .substring(0, 8);

        return userRepository.save(
                User.createLocal(
                        prefix + "-" + suffix
                                + "@example.com",
                        "encoded-password",
                        prefix + "-" + suffix,
                        (short) 2000,
                        Gender.NONE,
                        5
                )
        );
    }
}