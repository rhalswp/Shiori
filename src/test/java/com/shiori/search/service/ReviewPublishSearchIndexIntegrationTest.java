package com.shiori.search.service;

import com.shiori.book.entity.Book;
import com.shiori.book.repository.BookRepository;
import com.shiori.emotion.entity.Emotion;
import com.shiori.emotion.repository.EmotionRepository;
import com.shiori.genre.repository.GenreRepository;
import com.shiori.review.dto.request.ReviewWriteRequest;
import com.shiori.review.dto.response.ReviewCreateResponse;
import com.shiori.review.entity.ReviewStatus;
import com.shiori.review.service.ReviewPublishService;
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

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
class ReviewPublishSearchIndexIntegrationTest {

    @Autowired private UserRepository userRepository;
    @Autowired private BookRepository bookRepository;
    @Autowired private GenreRepository genreRepository;
    @Autowired private EmotionRepository emotionRepository;
    @Autowired private ReviewPublishService publishService;
    @Autowired private ElasticsearchOperations operations;
    @Autowired private JdbcTemplate jdbcTemplate;

    private Long userId;
    private Long bookId;
    private Long reviewId;

    @Test
    void publishingReviewCreatesRealSearchDocuments() {
        String suffix = UUID.randomUUID().toString().substring(0, 8);

        User user = userRepository.saveAndFlush(
                User.createLocal(
                        "publish-index-" + suffix + "@example.com",
                        "encoded-password",
                        "publish-" + suffix,
                        (short) 2000,
                        Gender.NONE,
                        5
                )
        );
        userId = user.getId();

        Book book = bookRepository.saveAndFlush(
                Book.create(
                        "978" + suffix,
                        "색인 발행 테스트 도서 " + suffix,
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

        ReviewWriteRequest request = new ReviewWriteRequest(
                "색인 발행 테스트 리뷰 " + suffix,
                "테스트 본문",
                bookId,
                null,
                (short) 8,
                List.of(emotion.getId()),
                List.of(),
                List.of(),
                null,
                ReviewStatus.PUBLISHED
        );

        ReviewCreateResponse response =
                publishService.publish(userId, request);
        reviewId = response.id();

        assertEquals(ReviewStatus.PUBLISHED, response.status());

        ReviewSearchDocument reviewDocument = operations.get(
                reviewId.toString(),
                ReviewSearchDocument.class
        );
        assertNotNull(reviewDocument);
        assertEquals(request.title(), reviewDocument.getTitle());
        assertEquals(bookId, reviewDocument.getBookId());
        assertTrue(
                reviewDocument.getEmotionIds().contains(emotion.getId())
        );

        BookSearchDocument bookDocument = operations.get(
                bookId.toString(),
                BookSearchDocument.class
        );
        assertNotNull(bookDocument);
        assertEquals(1, bookDocument.getReviewCount());
        assertTrue(
                bookDocument.getEmotionIds().contains(emotion.getId())
        );

        UserSearchDocument userDocument = operations.get(
                userId.toString(),
                UserSearchDocument.class
        );
        assertNotNull(userDocument);
        assertEquals(user.getNickname(), userDocument.getNickname());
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

        if (userId != null && bookId != null) {
            jdbcTemplate.update(
                    "DELETE FROM user_books WHERE user_id = ? AND book_id = ?",
                    userId,
                    bookId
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
        if (id != null) {
            operations.delete(id.toString(), documentType);
        }
    }
}