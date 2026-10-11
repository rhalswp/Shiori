package com.shiori.book.service;

import com.shiori.book.entity.Book;
import com.shiori.book.repository.BookRepository;
import com.shiori.genre.entity.Genre;
import com.shiori.genre.repository.GenreRepository;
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
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
class BookReadConcurrencyTest {

    @Autowired
    private BookReadCommandService readService;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private BookRepository bookRepository;

    @Autowired
    private GenreRepository genreRepository;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void marksReadOnce() throws Exception {
        User user = createUser();
        Book book = createBook();

        ExecutorService executor =
                Executors.newFixedThreadPool(2);

        CountDownLatch ready =
                new CountDownLatch(2);
        CountDownLatch start =
                new CountDownLatch(1);

        try {
            Future<?> first = executor.submit(
                    () -> markRead(
                            user.getId(),
                            book.getId(),
                            ready,
                            start
                    )
            );

            Future<?> second = executor.submit(
                    () -> markRead(
                            user.getId(),
                            book.getId(),
                            ready,
                            start
                    )
            );

            assertTrue(
                    ready.await(
                            5,
                            TimeUnit.SECONDS
                    )
            );

            start.countDown();

            first.get(10, TimeUnit.SECONDS);
            second.get(10, TimeUnit.SECONDS);

            Integer rowCount =
                    jdbcTemplate.queryForObject(
                            """
                            SELECT COUNT(*)
                            FROM user_books
                            WHERE user_id = ?
                              AND book_id = ?
                            """,
                            Integer.class,
                            user.getId(),
                            book.getId()
                    );

            String shelfStatus =
                    jdbcTemplate.queryForObject(
                            """
                            SELECT shelf_status
                            FROM user_books
                            WHERE user_id = ?
                              AND book_id = ?
                            """,
                            String.class,
                            user.getId(),
                            book.getId()
                    );

            Object readAt =
                    jdbcTemplate.queryForObject(
                            """
                            SELECT read_at
                            FROM user_books
                            WHERE user_id = ?
                              AND book_id = ?
                            """,
                            Object.class,
                            user.getId(),
                            book.getId()
                    );

            Integer readCount =
                    jdbcTemplate.queryForObject(
                            """
                            SELECT read_count
                            FROM books
                            WHERE id = ?
                            """,
                            Integer.class,
                            book.getId()
                    );

            Integer wishCount =
                    jdbcTemplate.queryForObject(
                            """
                            SELECT wish_count
                            FROM books
                            WHERE id = ?
                            """,
                            Integer.class,
                            book.getId()
                    );

            assertEquals(1, rowCount);
            assertEquals("READ", shelfStatus);
            assertNotNull(readAt);
            assertEquals(1, readCount);
            assertEquals(0, wishCount);
        } finally {
            executor.shutdownNow();

            jdbcTemplate.update(
                    """
                    DELETE FROM user_books
                    WHERE user_id = ?
                      AND book_id = ?
                    """,
                    user.getId(),
                    book.getId()
            );

            jdbcTemplate.update(
                    "DELETE FROM books WHERE id = ?",
                    book.getId()
            );

            jdbcTemplate.update(
                    "DELETE FROM users WHERE id = ?",
                    user.getId()
            );
        }
    }

    private void markRead(
            Long userId,
            Long bookId,
            CountDownLatch ready,
            CountDownLatch start
    ) {
        try {
            ready.countDown();
            start.await();

            readService.markRead(
                    userId,
                    bookId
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
                        "read-" + suffix + "@example.com",
                        "encoded-password",
                        "read-" + suffix,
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
                        "읽음 표시 동시성 테스트",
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