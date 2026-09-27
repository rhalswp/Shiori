package com.shiori.search.service;

import com.shiori.book.entity.Book;
import com.shiori.book.repository.BookRepository;
import com.shiori.book.repository.BookStatsRepository;
import com.shiori.book.service.BookEmotionStatsService;
import com.shiori.emotion.entity.Emotion;
import com.shiori.emotion.repository.EmotionRepository;
import com.shiori.genre.repository.GenreRepository;
import com.shiori.review.entity.Review;
import com.shiori.review.repository.ReviewRepository;
import com.shiori.review.service.ReviewDeleteService;
import com.shiori.search.document.BookSearchDocument;
import com.shiori.search.document.ReviewSearchDocument;
import com.shiori.search.document.UserSearchDocument;
import com.shiori.user.entity.Gender;
import com.shiori.user.entity.User;
import com.shiori.user.repository.UserRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.elasticsearch.core.ElasticsearchOperations;
import org.springframework.jdbc.core.JdbcTemplate;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
class ReviewDeleteSearchIndexIntegrationTest {

    @Autowired private UserRepository userRepository;
    @Autowired private BookRepository bookRepository;
    @Autowired private ReviewRepository reviewRepository;
    @Autowired private GenreRepository genreRepository;
    @Autowired private EmotionRepository emotionRepository;
    @Autowired private BookStatsRepository bookStatsRepository;
    @Autowired private BookEmotionStatsService emotionStatsService;
    @Autowired private SearchIndexService searchIndexService;
    @Autowired private ReviewDeleteService deleteService;
    @Autowired private ElasticsearchOperations operations;
    @Autowired private JdbcTemplate jdbcTemplate;

    private Long userId;
    private Long bookId;
    private Long reviewId;

    @Test
    void deletingPublishedReviewUpdatesRealSearchDocuments() {
        String suffix = UUID.randomUUID().toString().substring(0, 8);

        User user = userRepository.saveAndFlush(
                User.createLocal(
                        "index-" + suffix + "@example.com",
                        "encoded-password",
                        "index-" + suffix,
                        (short) 2000,
                        Gender.NONE,
                        5
                )
        );
        userId = user.getId();

        Book book = bookRepository.saveAndFlush(
                Book.create(
                        "978" + suffix,
                        "색인 삭제 테스트 도서 " + suffix,
                        "테스트 작가",
                        null,
                        null,
                        null,
                        null,
                        genreRepository.findAll().getFirst()
                )
        );
        bookId = book.getId();

        Emotion emotion = emotionRepository
                .findAllByOrderByDisplayOrderAsc()
                .getFirst();

        Review review = Review.draft(user);
        review.writeDraft(
                book,
                "색인 삭제 테스트 리뷰 " + suffix,
                "테스트 본문",
                (short) 8,
                Set.of(emotion),
                Set.of(),
                null
        );
        review.publish(
                OffsetDateTime.now(ZoneOffset.UTC)
                        .truncatedTo(ChronoUnit.MILLIS)
        );
        review = reviewRepository.saveAndFlush(review);
        reviewId = review.getId();

        assertEquals(
                1,
                bookStatsRepository.incrementPublishedReviewStats(
                        bookId, (short) 8
                )
        );
        emotionStatsService.refresh(book);
        jdbcTemplate.update(
                "UPDATE reviews SET view_count = 3 WHERE id = ?",
                reviewId
        );

        // 삭제 전 상태를 검증하기 위해 테스트 리뷰를 먼저 색인한다.
        searchIndexService.syncReview(reviewId);
        searchIndexService.syncBook(bookId);
        searchIndexService.syncUser(userId);

        System.out.printf(
                "테스트 ID: review=%d, book=%d, author=%d%n",
                reviewId, bookId, userId
        );

        assertNotNull(operations.get(
                reviewId.toString(), ReviewSearchDocument.class
        ));

        BookSearchDocument beforeBook = operations.get(
                bookId.toString(), BookSearchDocument.class
        );
        assertNotNull(beforeBook);
        assertEquals(1, beforeBook.getReviewCount());
        assertTrue(beforeBook.getEmotionIds().contains(emotion.getId()));

        UserSearchDocument beforeUser = operations.get(
                userId.toString(), UserSearchDocument.class
        );
        assertNotNull(beforeUser);
        assertEquals(3, beforeUser.getReviewViewCount());

        // 실제 삭제 서비스의 커밋 후 이벤트를 실행한다.
        deleteService.delete(userId, reviewId);

        assertNull(operations.get(
                reviewId.toString(), ReviewSearchDocument.class
        ));

        BookSearchDocument afterBook = operations.get(
                bookId.toString(), BookSearchDocument.class
        );
        assertNotNull(afterBook);
        assertEquals(0, afterBook.getReviewCount());
        assertTrue(afterBook.getEmotionIds().isEmpty());

        UserSearchDocument afterUser = operations.get(
                userId.toString(), UserSearchDocument.class
        );
        assertNotNull(afterUser);
        assertEquals(0, afterUser.getReviewViewCount());
    }

    @AfterEach
    void cleanUp() {
        deleteIndex(reviewId, ReviewSearchDocument.class);
        deleteIndex(bookId, BookSearchDocument.class);
        deleteIndex(userId, UserSearchDocument.class);

        if (reviewId != null) {
            jdbcTemplate.update(
                    "DELETE FROM review_emotions WHERE review_id = ?",
                    reviewId
            );
            jdbcTemplate.update(
                    "DELETE FROM review_hashtags WHERE review_id = ?",
                    reviewId
            );
            jdbcTemplate.update(
                    "DELETE FROM reviews WHERE id = ?",
                    reviewId
            );
        }
        if (bookId != null) {
            jdbcTemplate.update(
                    "DELETE FROM book_emotions WHERE book_id = ?",
                    bookId
            );
            jdbcTemplate.update(
                    "DELETE FROM books WHERE id = ?",
                    bookId
            );
        }
        if (userId != null) {
            jdbcTemplate.update(
                    "DELETE FROM users WHERE id = ?",
                    userId
            );
        }
    }

    private void deleteIndex(Long id, Class<?> documentType) {
        if (id == null) {
            return;
        }
        try {
            operations.delete(id.toString(), documentType);
        } catch (RuntimeException exception) {
            System.err.println(
                    "테스트 색인 정리 실패: " + documentType.getSimpleName()
                            + " id=" + id
            );
        }
    }
}