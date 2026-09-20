package com.shiori.book.entity;

import com.shiori.genre.repository.GenreRepository;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

@SpringBootTest
@Transactional
class BookMappingTest {

    @Autowired
    private EntityManager entityManager;
    @Autowired
    private GenreRepository genreRepository;
    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void savesBookUsingFlywaySchema() {
        String isbn = "978" + UUID.randomUUID().toString().substring(0, 10);
        Book book = Book.create(isbn, "테스트 도서", "작가", null, null, null,
                null, genreRepository.findAll().getFirst());

        // 영속성 캐시를 비운 뒤 DB에서 다시 읽어 Flyway 테이블과 Entity 매핑을 확인한다.
        entityManager.persist(book);
        entityManager.flush();
        entityManager.clear();
        Book saved = entityManager.find(Book.class, book.getId());

        assertEquals(isbn, saved.getIsbn());
        assertEquals("테스트 도서", saved.getTitle());
        assertEquals(BookAnalysisStatus.PENDING, saved.getAiAnalysisStatus());
        assertNotNull(saved.getGenre().getId());
        assertNotNull(saved.getCreatedAt());
    }

    @Test
    void rejectsNegativeWishCount() {
        String isbn =
                "979" + UUID.randomUUID()
                        .toString()
                        .substring(0, 10);

        Book book = Book.create(
                isbn,
                "찜 수 제약 테스트",
                "작가",
                null,
                null,
                null,
                null,
                genreRepository.findAll().getFirst()
        );

        entityManager.persist(book);
        entityManager.flush();

        assertThrows(
                DataIntegrityViolationException.class,
                () -> jdbcTemplate.update(
                        """
                        UPDATE books
                        SET wish_count = -1
                        WHERE id = ?
                        """,
                        book.getId()
                )
        );
    }
}
