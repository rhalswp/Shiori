package com.shiori.book.repository;

import com.shiori.book.entity.Book;
import com.shiori.book.entity.ShelfStatus;
import com.shiori.book.entity.UserBook;
import com.shiori.genre.entity.Genre;
import com.shiori.genre.repository.GenreRepository;
import com.shiori.user.entity.Gender;
import com.shiori.user.entity.User;
import com.shiori.user.repository.UserRepository;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.UUID;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

@SpringBootTest
@Transactional
class UserBookRepositoryTest {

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
    void countsMonthlyReads() {
        String suffix = UUID.randomUUID()
                .toString()
                .substring(0, 8);

        User user = saveUser(
                "reader-" + suffix + "@example.com",
                "reader-" + suffix
        );

        User other = saveUser(
                "other-" + suffix + "@example.com",
                "other-" + suffix
        );

        Genre genre = genreRepository.findAll()
                .stream()
                .findFirst()
                .orElseThrow();

        Book currentMonthBook = saveBook(
                suffix + "-01",
                "이번 달 도서",
                genre
        );

        Book previousMonthBook = saveBook(
                suffix + "-02",
                "지난달 도서",
                genre
        );

        Book nextMonthBook = saveBook(
                suffix + "-03",
                "다음 달 도서",
                genre
        );

        Book otherUserBook = saveBook(
                suffix + "-04",
                "다른 사용자 도서",
                genre
        );

        userBookRepository.save(
                UserBook.read(
                        user,
                        currentMonthBook,
                        OffsetDateTime.of(
                                2026,
                                9,
                                15,
                                12,
                                0,
                                0,
                                0,
                                ZoneOffset.UTC
                        )
                )
        );

        userBookRepository.save(
                UserBook.read(
                        user,
                        previousMonthBook,
                        OffsetDateTime.of(
                                2026,
                                8,
                                31,
                                23,
                                59,
                                59,
                                0,
                                ZoneOffset.UTC
                        )
                )
        );

        userBookRepository.save(
                UserBook.read(
                        user,
                        nextMonthBook,
                        OffsetDateTime.of(
                                2026,
                                10,
                                1,
                                0,
                                0,
                                0,
                                0,
                                ZoneOffset.UTC
                        )
                )
        );

        userBookRepository.save(
                UserBook.read(
                        other,
                        otherUserBook,
                        OffsetDateTime.of(
                                2026,
                                9,
                                20,
                                12,
                                0,
                                0,
                                0,
                                ZoneOffset.UTC
                        )
                )
        );

        entityManager.flush();
        entityManager.clear();

        OffsetDateTime startAt = OffsetDateTime.of(
                2026,
                9,
                1,
                0,
                0,
                0,
                0,
                ZoneOffset.UTC
        );

        OffsetDateTime endAt = OffsetDateTime.of(
                2026,
                10,
                1,
                0,
                0,
                0,
                0,
                ZoneOffset.UTC
        );

        long count = userBookRepository.countMonthlyReads(
                user.getId(),
                ShelfStatus.READ,
                startAt,
                endAt
        );

        assertEquals(1L, count);
    }

    @Test
    void findsLibraryBooksByType() {
        String suffix = UUID.randomUUID()
                .toString()
                .substring(0, 8);

        User user = saveUser(
                "library-" + suffix + "@example.com",
                "library-" + suffix
        );

        Genre genre = genreRepository.findAll()
                .stream()
                .findFirst()
                .orElseThrow();

        Book oldWish = saveBook(
                suffix + "-wish-01",
                "먼저 저장한 책",
                genre
        );

        Book newWish = saveBook(
                suffix + "-wish-02",
                "나중에 저장한 책",
                genre
        );

        Book oldRead = saveBook(
                suffix + "-read-01",
                "먼저 읽은 책",
                genre
        );

        Book newRead = saveBook(
                suffix + "-read-02",
                "나중에 읽은 책",
                genre
        );

        entityManager.createNativeQuery("""
                insert into user_books (
                    user_id,
                    book_id,
                    shelf_status,
                    read_at,
                    created_at
                )
                values (?1, ?2, 'WISH', null, ?3)
                """)
                .setParameter(1, user.getId())
                .setParameter(2, oldWish.getId())
                .setParameter(
                        3,
                        OffsetDateTime.of(
                                2026, 9, 1,
                                12, 0, 0, 0,
                                ZoneOffset.UTC
                        )
                )
                .executeUpdate();

        entityManager.createNativeQuery("""
                insert into user_books (
                    user_id,
                    book_id,
                    shelf_status,
                    read_at,
                    created_at
                )
                values (?1, ?2, 'WISH', null, ?3)
                """)
                .setParameter(1, user.getId())
                .setParameter(2, newWish.getId())
                .setParameter(
                        3,
                        OffsetDateTime.of(
                                2026, 9, 2,
                                12, 0, 0, 0,
                                ZoneOffset.UTC
                        )
                )
                .executeUpdate();

        userBookRepository.save(
                UserBook.read(
                        user,
                        oldRead,
                        OffsetDateTime.of(
                                2026, 9, 3,
                                12, 0, 0, 0,
                                ZoneOffset.UTC
                        )
                )
        );

        userBookRepository.save(
                UserBook.read(
                        user,
                        newRead,
                        OffsetDateTime.of(
                                2026, 9, 4,
                                12, 0, 0, 0,
                                ZoneOffset.UTC
                        )
                )
        );

        entityManager.flush();
        entityManager.clear();

        Page<UserBook> wishes =
                userBookRepository.findLibraryBooks(
                        user.getId(),
                        ShelfStatus.WISH,
                        PageRequest.of(0, 10)
                );

        Page<UserBook> reads =
                userBookRepository.findReadLibraryBooks(
                        user.getId(),
                        ShelfStatus.READ,
                        PageRequest.of(0, 10)
                );

        assertEquals(
                List.of(
                        "나중에 저장한 책",
                        "먼저 저장한 책"
                ),
                wishes.getContent()
                        .stream()
                        .map(entry -> entry.getBook().getTitle())
                        .toList()
        );

        assertEquals(
                List.of(
                        "나중에 읽은 책",
                        "먼저 읽은 책"
                ),
                reads.getContent()
                        .stream()
                        .map(entry -> entry.getBook().getTitle())
                        .toList()
        );
    }

    private User saveUser(
            String email,
            String nickname
    ) {
        return userRepository.save(
                User.createLocal(
                        email,
                        "encoded-password",
                        nickname,
                        (short) 2000,
                        Gender.NONE,
                        5
                )
        );
    }

    private Book saveBook(
            String isbn,
            String title,
            Genre genre
    ) {
        return bookRepository.save(
                Book.create(
                        isbn,
                        title,
                        "저자",
                        "출판사",
                        null,
                        null,
                        null,
                        genre
                )
        );
    }
}