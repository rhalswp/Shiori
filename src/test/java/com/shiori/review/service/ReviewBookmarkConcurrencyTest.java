package com.shiori.review.service;

import com.shiori.book.entity.Book;
import com.shiori.book.repository.BookRepository;
import com.shiori.genre.entity.Genre;
import com.shiori.genre.repository.GenreRepository;
import com.shiori.review.entity.Review;
import com.shiori.review.repository.ReviewBookmarkRepository;
import com.shiori.review.repository.ReviewRepository;
import com.shiori.user.entity.Gender;
import com.shiori.user.entity.User;
import com.shiori.user.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;

import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
class ReviewBookmarkConcurrencyTest {

    @Autowired
    private ReviewBookmarkService bookmarkService;

    @Autowired
    private ReviewBookmarkRepository bookmarkRepository;

    @Autowired
    private ReviewRepository reviewRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private BookRepository bookRepository;

    @Autowired
    private GenreRepository genreRepository;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void savesBookmarkOnce() throws Exception {
        User user = createUser();
        Book book = createBook();

        Review review = reviewRepository.saveAndFlush(
                Review.draft(user)
        );

        jdbcTemplate.update(
                """
                UPDATE reviews
                SET title = ?,
                    content = ?,
                    book_id = ?,
                    rating = ?,
                    status = 'PUBLISHED',
                    published_at = CURRENT_TIMESTAMP
                WHERE id = ?
                """,
                "동시 저장 테스트",
                "동시 저장 요청을 검증합니다.",
                book.getId(),
                8,
                review.getId()
        );

        ExecutorService executor =
                Executors.newFixedThreadPool(2);

        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch start = new CountDownLatch(1);

        try {
            Future<?> first = executor.submit(
                    () -> save(
                            user.getId(),
                            review.getId(),
                            ready,
                            start
                    )
            );

            Future<?> second = executor.submit(
                    () -> save(
                            user.getId(),
                            review.getId(),
                            ready,
                            start
                    )
            );

            ready.await();
            start.countDown();

            first.get();
            second.get();

            assertTrue(
                    bookmarkRepository
                            .existsByUserIdAndReviewId(
                                    user.getId(),
                                    review.getId()
                            )
            );

            Integer bookmarkCount =
                    jdbcTemplate.queryForObject(
                            """
                            SELECT bookmark_count
                            FROM reviews
                            WHERE id = ?
                            """,
                            Integer.class,
                            review.getId()
                    );

            Integer rowCount =
                    jdbcTemplate.queryForObject(
                            """
                            SELECT COUNT(*)
                            FROM review_bookmarks
                            WHERE user_id = ?
                              AND review_id = ?
                            """,
                            Integer.class,
                            user.getId(),
                            review.getId()
                    );

            assertEquals(1, bookmarkCount);
            assertEquals(1, rowCount);
        } finally {
            executor.shutdownNow();

            jdbcTemplate.update(
                    """
                    DELETE FROM review_bookmarks
                    WHERE review_id = ?
                    """,
                    review.getId()
            );

            jdbcTemplate.update(
                    """
                    DELETE FROM reviews
                    WHERE id = ?
                    """,
                    review.getId()
            );

            jdbcTemplate.update(
                    """
                    DELETE FROM books
                    WHERE id = ?
                    """,
                    book.getId()
            );

            jdbcTemplate.update(
                    """
                    DELETE FROM users
                    WHERE id = ?
                    """,
                    user.getId()
            );
        }
    }

    private void save(
            Long userId,
            Long reviewId,
            CountDownLatch ready,
            CountDownLatch start
    ) {
        try {
            ready.countDown();
            start.await();

            bookmarkService.save(
                    userId,
                    reviewId
            );
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException(exception);
        }
    }

    private User createUser() {
        String suffix = UUID.randomUUID()
                .toString()
                .substring(0, 8);

        return userRepository.saveAndFlush(
                User.createLocal(
                        "bookmark-" + suffix + "@example.com",
                        "encoded-password",
                        "bookmark-" + suffix,
                        (short) 2000,
                        Gender.NONE,
                        5
                )
        );
    }

    private Book createBook() {
        Genre genre = genreRepository.findAll()
                .stream()
                .findFirst()
                .orElseThrow();

        String isbn = "978"
                + UUID.randomUUID()
                .toString()
                .replace("-", "")
                .substring(0, 10);

        return bookRepository.saveAndFlush(
                Book.create(
                        isbn,
                        "동시 저장 테스트 도서",
                        "테스트 작가",
                        "테스트 출판사",
                        null,
                        null,
                        null,
                        genre
                )
        );
    }
}