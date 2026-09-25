package com.shiori.book.repository;

import com.shiori.book.entity.Book;
import com.shiori.genre.repository.GenreRepository;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;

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
}
