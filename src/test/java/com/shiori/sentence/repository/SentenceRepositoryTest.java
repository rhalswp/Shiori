package com.shiori.sentence.repository;

import com.shiori.sentence.entity.Sentence;
import com.shiori.book.entity.Book;
import com.shiori.user.entity.User;

import jakarta.persistence.EntityManager;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.jdbc.core.JdbcTemplate;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class SentenceRepositoryTest {

    @Autowired
    private SentenceRepository repository;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private EntityManager entityManager;

    @BeforeEach
    void hideExistingSentencesWithinTestTransaction() {
        jdbcTemplate.update("""
                UPDATE sentences
                SET deleted_at = now()
                WHERE deleted_at IS NULL
                """);
    }

    @Test
    void findsDeletedSentenceForUpdate() {
        Long userId = insertUser();
        Long bookId = insertBook();

        Long sentenceId = insertSentence(
                userId,
                bookId,
                "삭제된 문장"
        );

        jdbcTemplate.update(
                """
                UPDATE sentences
                SET deleted_at = now()
                WHERE id = ?
                """,
                sentenceId
        );

        Sentence sentence = repository
                .findForUpdate(sentenceId)
                .orElseThrow();

        assertThat(sentence.getId()).isEqualTo(sentenceId);
        assertThat(sentence.getUser().getId()).isEqualTo(userId);
        assertThat(sentence.getDeletedAt()).isNotNull();
    }

    @Test
    void findsBookSentences() {
        Long userId = insertUser();
        Long withdrawnUserId = insertUser();
        Long bookId = insertBook();
        Long otherBookId = insertBook();
        List<Long> candidateIds = new ArrayList<>();

        for (int i = 0; i < 7; i++) {
            candidateIds.add(
                    insertSentence(
                            userId,
                            bookId,
                            "추천 문장 " + i
                    )
            );
        }

        Long deletedId = insertSentence(
                userId,
                bookId,
                "삭제된 문장"
        );

        insertSentence(
                userId,
                otherBookId,
                "다른 도서 문장"
        );

        insertSentence(
                withdrawnUserId,
                bookId,
                "탈퇴한 사용자 문장"
        );

        jdbcTemplate.update(
                """
                UPDATE sentences
                SET deleted_at = now()
                WHERE id = ?
                """,
                deletedId
        );

        jdbcTemplate.update(
                """
                UPDATE users
                SET deleted_at = now()
                WHERE id = ?
                """,
                withdrawnUserId
        );

        List<SentenceSummary> result =
                repository.findRandomByBookId(bookId);

        assertThat(result).hasSize(5);

        assertThat(result)
                .extracting(SentenceSummary::getId)
                .doesNotHaveDuplicates()
                .allMatch(candidateIds::contains);

        assertThat(result)
                .extracting(SentenceSummary::getBookId)
                .containsOnly(bookId);
    }

    @Test
    void findsUserSentences() {
        Long userId = insertUser();
        Long otherUserId = insertUser();
        Long bookId = insertBook();

        Long oldId = insertSentence(
                userId,
                bookId,
                "이전 문장"
        );

        Long newId = insertSentence(
                userId,
                bookId,
                "최근 문장"
        );

        Long deletedId = insertSentence(
                userId,
                bookId,
                "삭제된 문장"
        );

        insertSentence(
                otherUserId,
                bookId,
                "다른 사용자 문장"
        );

        jdbcTemplate.update(
                """
                UPDATE sentences
                SET created_at = now() - interval '1 day'
                WHERE id = ?
                """,
                oldId
        );

        jdbcTemplate.update(
                """
                UPDATE sentences
                SET deleted_at = now()
                WHERE id = ?
                """,
                deletedId
        );

        List<SentenceSummary> result =
                repository.findByUserId(userId);

        assertThat(result)
                .extracting(SentenceSummary::getId)
                .containsExactly(newId, oldId);

        assertThat(result)
                .extracting(SentenceSummary::getContent)
                .containsExactly("최근 문장", "이전 문장");
    }
    @Test
    void returnsFiveDistinctSentences() {
        Long userId = insertUser();
        Long bookId = insertBook();
        List<Long> candidateIds = new ArrayList<>();

        for (int i = 0; i < 7; i++) {
            candidateIds.add(
                    insertSentence(userId, bookId, "테스트 문장 " + i)
            );
        }

        List<SentenceSummary> result = repository.findRandomSentences();

        assertThat(result).hasSize(5);
        assertThat(result)
                .extracting(SentenceSummary::getId)
                .doesNotHaveDuplicates()
                .allMatch(candidateIds::contains);
    }

    @Test
    void excludesDeletedSentencesAndWithdrawnUsers() {
        Long userId = insertUser();
        Long withdrawnUserId = insertUser();
        Long bookId = insertBook();

        Long availableId = insertSentence(userId, bookId, "노출할 문장");
        Long deletedId = insertSentence(userId, bookId, "삭제된 문장");
        insertSentence(withdrawnUserId, bookId, "탈퇴한 사용자의 문장");

        jdbcTemplate.update(
                "UPDATE sentences SET deleted_at = now() WHERE id = ?",
                deletedId
        );

        jdbcTemplate.update(
                "UPDATE users SET deleted_at = now() WHERE id = ?",
                withdrawnUserId
        );

        List<SentenceSummary> result = repository.findRandomSentences();

        assertThat(result)
                .extracting(SentenceSummary::getId)
                .containsExactly(availableId);

        assertThat(result.getFirst().getContent())
                .isEqualTo("노출할 문장");

        assertThat(result.getFirst().getBookId())
                .isEqualTo(bookId);

        assertThat(result.getFirst().getAuthorId())
                .isEqualTo(userId);

        String expectedNickname = jdbcTemplate.queryForObject(
                "SELECT nickname FROM users WHERE id = ?",
                String.class,
                userId
        );

        assertThat(result.getFirst().getAuthorNickname())
                .isEqualTo(expectedNickname);

        assertThat(result.getFirst().getBookTitle())
                .isEqualTo("문장 테스트 도서");
    }

    @Test
    void returnsEmptyListWhenNoSentencesAreAvailable() {
        assertThat(repository.findRandomSentences()).isEmpty();
    }

    private Long insertUser() {
        String suffix = UUID.randomUUID().toString()
                .replace("-", "")
                .substring(0, 12);

        return jdbcTemplate.queryForObject(
                """
                INSERT INTO users (
                    email, password, nickname, birth_year, gender
                )
                VALUES (?, 'test-password', ?, 2000, 'NONE')
                RETURNING id
                """,
                Long.class,
                "sentence-" + suffix + "@example.com",
                "sentence" + suffix
        );
    }

    @Test
    void savesSentence() {
        Long userId = insertUser();
        Long bookId = insertBook();

        User user = entityManager.find(
                User.class,
                userId
        );
        Book book = entityManager.find(
                Book.class,
                bookId
        );

        Sentence sentence = Sentence.create(
                user,
                book,
                "기억하고 싶은 문장"
        );

        Sentence saved =
                repository.saveAndFlush(sentence);

        entityManager.clear();

        Sentence found = repository
                .findById(saved.getId())
                .orElseThrow();

        assertThat(found.getContent())
                .isEqualTo("기억하고 싶은 문장");
        assertThat(found.getUser().getId())
                .isEqualTo(userId);
        assertThat(found.getBook().getId())
                .isEqualTo(bookId);
    }

    private Long insertBook() {
        Long genreId = jdbcTemplate.queryForObject(
                "SELECT id FROM genres ORDER BY id LIMIT 1",
                Long.class
        );

        return jdbcTemplate.queryForObject(
                """
                INSERT INTO books (isbn, title, genre_id)
                VALUES (?, '문장 테스트 도서', ?)
                RETURNING id
                """,
                Long.class,
                "qt-" + UUID.randomUUID().toString().substring(0, 12),
                genreId
        );
    }

    private Long insertSentence(Long userId, Long bookId, String content) {
        return jdbcTemplate.queryForObject(
                """
                INSERT INTO sentences (user_id, book_id, content)
                VALUES (?, ?, ?)
                RETURNING id
                """,
                Long.class,
                userId,
                bookId,
                content
        );
    }
}