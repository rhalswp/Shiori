package com.shiori.book.repository;

import com.shiori.book.entity.Book;
import com.shiori.book.entity.UserBook;
import com.shiori.genre.repository.GenreRepository;
import com.shiori.user.entity.Gender;
import com.shiori.user.entity.User;
import com.shiori.user.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
@Transactional
class UserBookRepoTest {

    @Autowired
    private UserBookRepository userBookRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private BookRepository bookRepository;

    @Autowired
    private GenreRepository genreRepository;

    @Test
    void findsOnlyOwnersEntryForBook() {
        User owner = createUser();
        User other = createUser();
        Book book = bookRepository.saveAndFlush(Book.create(
                "9780000000001",
                "테스트 도서",
                "작가",
                null,
                null,
                null,
                null,
                genreRepository.findAll().getFirst()
        ));
        UserBook ownEntry = userBookRepository.saveAndFlush(
                UserBook.read(owner, book, OffsetDateTime.now())
        );
        userBookRepository.saveAndFlush(
                UserBook.read(other, book, OffsetDateTime.now())
        );

        UserBook found = userBookRepository.findByUser_IdAndBook_Id(
                owner.getId(), book.getId()
        ).orElseThrow();

        assertEquals(ownEntry.getId(), found.getId());
        assertTrue(userBookRepository.findByUser_IdAndBook_Id(
                owner.getId(), Long.MAX_VALUE
        ).isEmpty());
    }

    private User createUser() {
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        return userRepository.saveAndFlush(User.createLocal(
                "shelf-" + suffix + "@example.com",
                "encoded-password",
                "shelf-" + suffix,
                (short) 2000,
                Gender.NONE,
                5
        ));
    }
}
