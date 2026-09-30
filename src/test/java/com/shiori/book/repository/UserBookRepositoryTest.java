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

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.UUID;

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