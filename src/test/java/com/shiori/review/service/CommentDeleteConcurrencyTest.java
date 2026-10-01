package com.shiori.review.service;

import com.shiori.book.entity.Book;
import com.shiori.book.repository.BookRepository;
import com.shiori.genre.entity.Genre;
import com.shiori.genre.repository.GenreRepository;
import com.shiori.global.exception.BusinessException;
import com.shiori.notification.service.NotificationEventService;
import com.shiori.review.dto.request.CommentCreateRequest;
import com.shiori.review.dto.response.CommentCreateResponse;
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
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;

@SpringBootTest
class CommentDeleteConcurrencyTest {

    @Autowired
    private CommentCreateService commentCreateService;

    @Autowired
    private CommentDeleteService commentDeleteService;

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
    void deletesCommentOnce() throws Exception {
        User owner = createUser("owner");
        Book book = createBook();

        Review review = reviewRepository.saveAndFlush(
                Review.draft(owner)
        );

        publishReview(review, book);

        CommentCreateResponse created =
                commentCreateService.create(
                        owner.getId(),
                        review.getId(),
                        new CommentCreateRequest(
                                "삭제할 댓글",
                                null
                        )
                );

        ExecutorService executor =
                Executors.newFixedThreadPool(2);

        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch start = new CountDownLatch(1);

        try {
            Future<Boolean> first = executor.submit(
                    () -> delete(
                            owner.getId(),
                            created.id(),
                            ready,
                            start
                    )
            );

            Future<Boolean> second = executor.submit(
                    () -> delete(
                            owner.getId(),
                            created.id(),
                            ready,
                            start
                    )
            );

            ready.await();
            start.countDown();

            int successCount =
                    (first.get() ? 1 : 0)
                            + (second.get() ? 1 : 0);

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

            Integer deletedCount =
                    jdbcTemplate.queryForObject(
                            """
                            SELECT COUNT(*)
                            FROM comments
                            WHERE id = ?
                              AND deleted_at IS NOT NULL
                            """,
                            Integer.class,
                            created.id()
                    );

            assertEquals(1, successCount);
            assertEquals(0, commentCount);
            assertEquals(1, deletedCount);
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

            deleteUser(owner.getId());
        }
    }

    @Test
    void createsReplyWhileDeleting() throws Exception {
        User owner = createUser("owner");
        User replier = createUser("replier");
        Book book = createBook();

        Review review = reviewRepository.saveAndFlush(
                Review.draft(owner)
        );

        publishReview(review, book);

        CommentCreateResponse parent =
                commentCreateService.create(
                        owner.getId(),
                        review.getId(),
                        new CommentCreateRequest(
                                "삭제할 부모 댓글",
                                null
                        )
                );

        ExecutorService executor =
                Executors.newFixedThreadPool(2);

        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch start = new CountDownLatch(1);

        try {
            Future<Boolean> replyResult = executor.submit(
                    () -> createReply(
                            replier.getId(),
                            review.getId(),
                            parent.id(),
                            ready,
                            start
                    )
            );

            Future<Boolean> deleteResult = executor.submit(
                    () -> delete(
                            owner.getId(),
                            parent.id(),
                            ready,
                            start
                    )
            );

            assertTrue(
                    ready.await(5, TimeUnit.SECONDS)
            );

            start.countDown();

            boolean replySucceeded =
                    replyResult.get(5, TimeUnit.SECONDS);

            boolean deleteSucceeded =
                    deleteResult.get(5, TimeUnit.SECONDS);

            Integer replyCount = jdbcTemplate.queryForObject(
                    """
                    SELECT COUNT(*)
                    FROM comments
                    WHERE parent_id = ?
                    """,
                    Integer.class,
                    parent.id()
            );

            Integer deletedCount = jdbcTemplate.queryForObject(
                    """
                    SELECT COUNT(*)
                    FROM comments
                    WHERE id = ?
                      AND deleted_at IS NOT NULL
                    """,
                    Integer.class,
                    parent.id()
            );

            Integer commentCount = jdbcTemplate.queryForObject(
                    """
                    SELECT comment_count
                    FROM reviews
                    WHERE id = ?
                    """,
                    Integer.class,
                    review.getId()
            );

            assertTrue(deleteSucceeded);
            assertEquals(
                    replySucceeded ? 1 : 0,
                    replyCount
            );
            assertEquals(1, deletedCount);
            assertEquals(replyCount, commentCount);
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

            deleteUser(replier.getId());
            deleteUser(owner.getId());
        }
    }

    private boolean createReply(
            Long userId,
            Long reviewId,
            Long parentId,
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
                            "동시에 작성한 답글",
                            parentId
                    )
            );

            return true;
        } catch (BusinessException exception) {
            return false;
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException(exception);
        }
    }

    private boolean delete(
            Long userId,
            Long commentId,
            CountDownLatch ready,
            CountDownLatch start
    ) {
        try {
            ready.countDown();
            start.await();

            commentDeleteService.delete(
                    userId,
                    commentId
            );

            return true;
        } catch (BusinessException exception) {
            return false;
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
                "댓글 삭제 테스트",
                "댓글 삭제 동시성 테스트 본문",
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
                        "댓글 삭제 테스트 도서",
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