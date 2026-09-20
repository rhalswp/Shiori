package com.shiori.book.entity;

import com.shiori.genre.repository.GenreRepository;
import com.shiori.user.entity.Gender;
import com.shiori.user.entity.User;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

@SpringBootTest
@Transactional
class UserBookMappingTest {

    @Autowired
    private EntityManager entityManager;
    @Autowired
    private GenreRepository genreRepository;
    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void savesReadEntryUsingFlywaySchema() {
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        User user = User.createLocal("shelf-" + suffix + "@example.com",
                "encoded-password", "shelf-" + suffix, (short) 2000, Gender.NONE, 5);
        Book book = Book.create("978" + suffix, "읽은 도서", "작가", null,
                null, null, null, genreRepository.findAll().getFirst());
        OffsetDateTime readAt = OffsetDateTime.now(ZoneOffset.UTC)
                .truncatedTo(ChronoUnit.MICROS);
        entityManager.persist(user);
        entityManager.persist(book);
        UserBook entry = UserBook.read(user, book, readAt);

        // 영속성 캐시를 비운 뒤 DB에서 다시 읽어 상태와 읽은 날짜를 확인한다.
        entityManager.persist(entry);
        entityManager.flush();
        entityManager.clear();
        UserBook saved = entityManager.find(UserBook.class, entry.getId());

        assertEquals(ShelfStatus.READ, saved.getShelfStatus());
        assertEquals(readAt.toInstant(), saved.getReadAt().toInstant());
        assertEquals(user.getId(), saved.getUser().getId());
        assertEquals(book.getId(), saved.getBook().getId());
        assertNotNull(saved.getCreatedAt());
    }

    @Test
    void rejectsReadAtForWishEntry() {
        String suffix =
                UUID.randomUUID().toString().substring(0, 8);

        User user = User.createLocal(
                "wish-" + suffix + "@example.com",
                "encoded-password",
                "wish-" + suffix,
                (short) 2000,
                Gender.NONE,
                5
        );

        Book book = Book.create(
                "979" + suffix,
                "찜한 도서",
                "작가",
                null,
                null,
                null,
                null,
                genreRepository.findAll().getFirst()
        );

        entityManager.persist(user);
        entityManager.persist(book);
        entityManager.flush();

        assertThrows(
                DataIntegrityViolationException.class,
                () -> jdbcTemplate.update(
                        """
                        INSERT INTO user_books (
                            user_id,
                            book_id,
                            shelf_status,
                            read_at
                        )
                        VALUES (?, ?, 'WISH', now())
                        """,
                        user.getId(),
                        book.getId()
                )
        );
    }
}
