package com.shiori.book.repository;

import com.shiori.book.entity.Book;
import com.shiori.genre.repository.GenreRepository;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;

import static java.util.stream.Collectors.toSet;

@SpringBootTest
@Transactional
class BookRepositoryTest {

    @Autowired
    private BookRepository bookRepository;

    @Autowired
    private GenreRepository genreRepository;

    @Autowired
    private EntityManager entityManager;

    @Test
    void findsExistingBookById() {
        String isbn = "978" + UUID.randomUUID().toString().substring(0, 10);
        Book book = Book.create(isbn, "기존 도서", "작가", null, null, null,
                null, genreRepository.findAll().getFirst());
        bookRepository.save(book);

        // 영속성 캐시를 비운 뒤 도서 ID로 실제 DB에서 다시 조회한다.
        entityManager.flush();
        entityManager.clear();
        Book found = bookRepository.findById(book.getId()).orElseThrow();

        assertEquals(isbn, found.getIsbn());
    }
    @Test
    void findsBooksByIsbnList() {
        String firstIsbn =
                "978" + UUID.randomUUID()
                        .toString()
                        .substring(0, 10);
        String secondIsbn =
                "979" + UUID.randomUUID()
                        .toString()
                        .substring(0, 10);

        Book first = Book.create(
                firstIsbn,
                "첫 번째 도서",
                "첫 번째 작가",
                null,
                null,
                null,
                null,
                genreRepository.findAll().getFirst()
        );

        Book second = Book.create(
                secondIsbn,
                "두 번째 도서",
                "두 번째 작가",
                null,
                null,
                null,
                null,
                genreRepository.findAll().getFirst()
        );

        bookRepository.saveAll(
                List.of(first, second)
        );

        entityManager.flush();
        entityManager.clear();

        List<Book> found =
                bookRepository.findAllByIsbnIn(
                        List.of(
                                firstIsbn,
                                secondIsbn,
                                "없는 ISBN"
                        )
                );

        Set<String> foundIsbns = found.stream()
                .map(Book::getIsbn)
                .collect(toSet());

        assertEquals(
                Set.of(firstIsbn, secondIsbn),
                foundIsbns
        );
    }

    @Test
    void insertsBookOnlyOnceByIsbn() {
        String isbn =
                "978" + UUID.randomUUID()
                        .toString()
                        .substring(0, 10);

        Long genreId = genreRepository
                .findAll()
                .getFirst()
                .getId();

        int firstInsert =
                bookRepository.insertIfAbsent(
                        isbn,
                        "동시 저장 도서",
                        "테스트 작가",
                        "테스트 출판사",
                        null,
                        genreId
                );

        int secondInsert =
                bookRepository.insertIfAbsent(
                        isbn,
                        "동시 저장 도서",
                        "테스트 작가",
                        "테스트 출판사",
                        null,
                        genreId
                );

        entityManager.flush();
        entityManager.clear();

        Book saved = bookRepository
                .findByIsbn(isbn)
                .orElseThrow();

        assertEquals(1, firstInsert);
        assertEquals(0, secondInsert);
        assertEquals("동시 저장 도서", saved.getTitle());
    }
}
