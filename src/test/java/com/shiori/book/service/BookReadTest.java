package com.shiori.book.service;

import com.shiori.book.entity.Book;
import com.shiori.book.entity.ShelfStatus;
import com.shiori.book.entity.UserBook;
import com.shiori.book.repository.BookRepository;
import com.shiori.book.repository.UserBookRepository;
import com.shiori.genre.repository.GenreRepository;
import com.shiori.user.entity.Gender;
import com.shiori.user.entity.User;
import com.shiori.user.repository.UserRepository;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;

@SpringBootTest
@Transactional
class BookReadTest {

    @Autowired
    private BookReadService service;

    @Autowired
    private UserBookRepository userBookRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private BookRepository bookRepository;

    @Autowired
    private GenreRepository genreRepository;

    @Autowired
    private EntityManager entityManager;

    @Test
    void addsMissingBookAsRead() {
        User user = createUser();
        Book book = createBook();
        OffsetDateTime readAt = OffsetDateTime.parse("2026-09-18T10:00:00+09:00");

        service.markRead(user, book, readAt);
        entityManager.flush();
        entityManager.clear();

        UserBook entry = userBookRepository.findByUser_IdAndBook_Id(
                user.getId(), book.getId()
        ).orElseThrow();
        Book savedBook = bookRepository.findById(book.getId()).orElseThrow();
        assertEquals(ShelfStatus.READ, entry.getShelfStatus());
        assertEquals(readAt.toInstant(), entry.getReadAt().toInstant());
        assertEquals(1, savedBook.getReadCount());
    }

    @Test
    void keepsExistingReadDateAndCount() {
        User user = createUser();
        Book book = createBook();
        OffsetDateTime first = OffsetDateTime.parse("2026-09-18T10:00:00+09:00");

        service.markRead(user, book, first);
        service.markRead(user, book, first.plusDays(1));
        entityManager.flush();
        entityManager.clear();

        UserBook entry = userBookRepository.findByUser_IdAndBook_Id(
                user.getId(), book.getId()
        ).orElseThrow();
        Book savedBook = bookRepository.findById(book.getId()).orElseThrow();
        assertEquals(first.toInstant(), entry.getReadAt().toInstant());
        assertEquals(1, savedBook.getReadCount());
    }

    @Test
    void movesWishedBookToRead() {
        User user = createUser();
        Book book = createBook();
        entityManager.createNativeQuery(
                        "INSERT INTO user_books (user_id, book_id, shelf_status) VALUES (:userId, :bookId, 'WISH')"
                )
                .setParameter("userId", user.getId())
                .setParameter("bookId", book.getId())
                .executeUpdate();
        entityManager.createNativeQuery("UPDATE books SET wish_count = 1 WHERE id = :bookId")
                .setParameter("bookId", book.getId())
                .executeUpdate();
        entityManager.clear();

        User savedUser = userRepository.findById(user.getId()).orElseThrow();
        Book wishedBook = bookRepository.findById(book.getId()).orElseThrow();
        service.markRead(savedUser, wishedBook, OffsetDateTime.now());
        entityManager.flush();
        entityManager.clear();

        UserBook entry = userBookRepository.findByUser_IdAndBook_Id(
                user.getId(), book.getId()
        ).orElseThrow();
        Book savedBook = bookRepository.findById(book.getId()).orElseThrow();
        assertEquals(ShelfStatus.READ, entry.getShelfStatus());
        assertEquals(1, savedBook.getReadCount());
        assertEquals(0, savedBook.getWishCount());
    }

    private User createUser() {
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        return userRepository.saveAndFlush(User.createLocal(
                "read-" + suffix + "@example.com",
                "encoded-password",
                "read-" + suffix,
                (short) 2000,
                Gender.NONE,
                5
        ));
    }

    private Book createBook() {
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        return bookRepository.saveAndFlush(Book.create(
                "978" + suffix,
                "테스트 도서",
                "작가",
                null,
                null,
                null,
                null,
                genreRepository.findAll().getFirst()
        ));
    }
}
