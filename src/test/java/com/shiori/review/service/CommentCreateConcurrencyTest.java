package com.shiori.review.service;

import com.shiori.book.entity.Book;
import com.shiori.book.repository.BookRepository;
import com.shiori.genre.entity.Genre;
import com.shiori.genre.repository.GenreRepository;
import com.shiori.notification.service.NotificationEventService;
import com.shiori.review.dto.request.CommentCreateRequest;
import com.shiori.review.entity.Review;
import com.shiori.review.repository.ReviewRepository;
import com.shiori.user.entity.Gender;
import com.shiori.user.entity.User;
import com.shiori.user.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.junit.jupiter.api.Assertions.assertEquals;

@SpringBootTest
class CommentCreateConcurrencyTest {

    @Autowired
    private CommentCreateService commentCreateService;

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

    @MockitoBean
    private NotificationEventService notificationEventService;

    @Test
    void createsCommentsSafely() throws Exception {
        User owner = createUser("owner");
        User firstUser = createUser("first");
        User secondUser = createUser("second");
        Book book = createBook();

        Review review = reviewRepository.saveAndFlush(
                Review.draft(owner)
        );

        publishReview(review, book);

        ExecutorService executor =
                Executors.newFixedThreadPool(2);

        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch start = new CountDownLatch(1);

        try {
            Future<?> first = executor.submit(
                    () -> create(
                            firstUser.getId(),
                            review.getId(),
                            "첫 번째 댓글",
                            ready,
                            start
                    )
            );

            Future<?> second = executor.submit(
                    () -> create(
                            secondUser.getId(),
                            review.getId(),
                            "두 번째 댓글",
                            ready,
                            start
                    )
            );

            ready.await();
            start.countDown();

            first.get();
            second.get();

            Integer commentCount =
                    jdbcTemplate.queryForObject(
                            """
                            SELECT comment_count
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
                            FROM comments
                            WHERE review_id = ?
                              AND deleted_at IS NULL
                            """,
                            Integer.class,
                            review.getId()
                    );

            assertEquals(2, commentCount);
            assertEquals(2, rowCount);
        } finally {
            executor.shutdownNow();

            jdbcTemplate.update(
                    """
                    DELETE FROM comments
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

            deleteUser(firstUser.getId());
            deleteUser(secondUser.getId());
            deleteUser(owner.getId());
        }
    }

    private void create(
            Long userId,
            Long reviewId,
            String content,
            CountDownLatch ready,
            CountDownLatch start
    ) {
        try {
            ready.countDown();
            start.await();

            commentCreateService.create(
                    userId,
                    reviewId,
                    new CommentCreateRequest(
                            content,
                            null
                    )
            );
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException(exception);
        }
    }

    private void publishReview(
            Review review,
            Book book
    ) {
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
                "동시 댓글 테스트",
                "동시 댓글 작성 테스트 본문",
                book.getId(),
                8,
                review.getId()
        );
    }

    private User createUser(String prefix) {
        String suffix = UUID.randomUUID()
                .toString()
                .substring(0, 8);

        return userRepository.saveAndFlush(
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
                        "동시 댓글 테스트 도서",
                        "테스트 작가",
                        "테스트 출판사",
                        null,
                        null,
                        null,
                        genre
                )
        );
    }

    private void deleteUser(Long userId) {
        jdbcTemplate.update(
                """
                DELETE FROM users
                WHERE id = ?
                """,
                userId
        );
    }
}