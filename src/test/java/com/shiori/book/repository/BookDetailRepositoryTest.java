package com.shiori.book.repository;

import com.shiori.book.entity.Book;
import com.shiori.book.entity.BookEmotion;
import com.shiori.book.entity.ShelfStatus;
import com.shiori.book.entity.UserBook;
import com.shiori.emotion.entity.Emotion;
import com.shiori.emotion.repository.EmotionRepository;
import com.shiori.genre.repository.GenreRepository;
import com.shiori.review.entity.Hashtag;
import com.shiori.review.entity.Review;
import com.shiori.review.entity.ReviewStatus;
import com.shiori.review.repository.HashtagRepository;
import com.shiori.review.repository.ReviewRepository;
import com.shiori.user.entity.Gender;
import com.shiori.user.entity.User;
import com.shiori.user.repository.UserRepository;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.PageRequest;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
@Transactional
class BookDetailRepositoryTest {

    @Autowired
    private BookRepository bookRepository;

    @Autowired
    private BookEmotionRepository bookEmotionRepository;

    @Autowired
    private UserBookRepository userBookRepository;

    @Autowired
    private HashtagRepository hashtagRepository;

    @Autowired
    private ReviewRepository reviewRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private EmotionRepository emotionRepository;

    @Autowired
    private GenreRepository genreRepository;

    @Autowired
    private EntityManager entityManager;

    @Test
    void findsBookDetailAndUserShelfStatus() {
        Book book = createBook();
        User user = createUser();

        userBookRepository.save(
                UserBook.read(
                        user,
                        book,
                        OffsetDateTime.now(ZoneOffset.UTC)
                )
        );

        entityManager.flush();
        entityManager.clear();

        Book found = bookRepository.findDetailById(
                book.getId()
        ).orElseThrow();

        UserBook userBook =
                userBookRepository.findByUser_IdAndBook_Id(
                        user.getId(),
                        book.getId()
                ).orElseThrow();

        assertEquals(book.getId(), found.getId());
        assertEquals("도서 상세 테스트", found.getTitle());
        assertEquals(
                book.getGenre().getId(),
                found.getGenre().getId()
        );
        assertEquals(
                ShelfStatus.READ,
                userBook.getShelfStatus()
        );
    }

    @Test
    void findsTopThreeBookEmotionsInScoreOrder() {
        Book book = createBook();

        List<Emotion> emotions =
                emotionRepository
                        .findAllByOrderByDisplayOrderAsc();

        assertTrue(emotions.size() >= 4);

        saveEmotion(
                book,
                emotions.get(0),
                "0.100"
        );
        saveEmotion(
                book,
                emotions.get(1),
                "0.900"
        );
        saveEmotion(
                book,
                emotions.get(2),
                "0.700"
        );
        saveEmotion(
                book,
                emotions.get(3),
                "0.800"
        );

        entityManager.flush();
        entityManager.clear();

        List<BookEmotion> result =
                bookEmotionRepository
                        .findTop3ByBook_IdOrderByMergedScoreDescEmotion_IdAsc(
                                book.getId()
                        );

        assertEquals(3, result.size());
        assertEquals(
                new BigDecimal("0.900"),
                result.get(0).getMergedScore()
        );
        assertEquals(
                new BigDecimal("0.800"),
                result.get(1).getMergedScore()
        );
        assertEquals(
                new BigDecimal("0.700"),
                result.get(2).getMergedScore()
        );
    }

    @Test
    void findsPopularHashtagsFromPublishedReviews() {
        Book book = createBook();

        Emotion emotion =
                emotionRepository
                        .findAllByOrderByDisplayOrderAsc()
                        .getFirst();

        Hashtag common = hashtagRepository.save(
                Hashtag.create(
                        unique("인생책")
                )
        );

        Hashtag single = hashtagRepository.save(
                Hashtag.create(
                        unique("성장")
                )
        );

        createPublishedReview(
                createUser(),
                book,
                emotion,
                Set.of(common, single)
        );

        createPublishedReview(
                createUser(),
                book,
                emotion,
                Set.of(common)
        );

        createDraftReview(
                createUser(),
                book,
                emotion,
                Set.of(single)
        );

        entityManager.flush();
        entityManager.clear();

        List<HashtagRepository.PopularHashtagCount> result =
                hashtagRepository.findPopularByBookId(
                        book.getId(),
                        ReviewStatus.PUBLISHED,
                        PageRequest.of(0, 5)
                );

        assertEquals(2, result.size());

        assertEquals(
                common.getId(),
                result.get(0).getId()
        );
        assertEquals(
                2L,
                result.get(0).getUsageCount()
        );

        assertEquals(
                single.getId(),
                result.get(1).getId()
        );
        assertEquals(
                1L,
                result.get(1).getUsageCount()
        );
    }

    private void saveEmotion(
            Book book,
            Emotion emotion,
            String score
    ) {
        BookEmotion bookEmotion =
                BookEmotion.create(
                        book,
                        emotion
                );

        bookEmotion.updateReviewMeasurement(
                new BigDecimal(score),
                1,
                new BigDecimal(score)
        );

        bookEmotionRepository.save(bookEmotion);
    }

    private Review createPublishedReview(
            User user,
            Book book,
            Emotion emotion,
            Set<Hashtag> hashtags
    ) {
        Review review = Review.draft(user);

        review.writeDraft(
                book,
                "발행 리뷰",
                "리뷰 본문",
                (short) 8,
                Set.of(emotion),
                hashtags,
                null
        );

        review.publish(
                OffsetDateTime.now(ZoneOffset.UTC)
        );

        return reviewRepository.save(review);
    }

    private Review createDraftReview(
            User user,
            Book book,
            Emotion emotion,
            Set<Hashtag> hashtags
    ) {
        Review review = Review.draft(user);

        review.writeDraft(
                book,
                "임시 리뷰",
                "임시 리뷰 본문",
                (short) 8,
                Set.of(emotion),
                hashtags,
                null
        );

        return reviewRepository.save(review);
    }

    private Book createBook() {
        return bookRepository.save(
                Book.create(
                        uniqueIsbn(),
                        "도서 상세 테스트",
                        "테스트 작가",
                        "테스트 출판사",
                        "https://image.example/book.jpg",
                        "책 소개",
                        null,
                        genreRepository
                                .findAll()
                                .getFirst()
                )
        );
    }

    private User createUser() {
        String suffix = UUID.randomUUID()
                .toString()
                .substring(0, 8);

        return userRepository.save(
                User.createLocal(
                        "book-detail-"
                                + suffix
                                + "@example.com",
                        "encoded-password",
                        "detail-" + suffix,
                        (short) 2000,
                        Gender.NONE,
                        5
                )
        );
    }

    private String unique(String prefix) {
        return prefix
                + "-"
                + UUID.randomUUID()
                .toString()
                .substring(0, 8);
    }

    private String uniqueIsbn() {
        return "978"
                + UUID.randomUUID()
                .toString()
                .replace("-", "")
                .substring(0, 10);
    }
}