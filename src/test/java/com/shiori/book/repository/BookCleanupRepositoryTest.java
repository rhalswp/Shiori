package com.shiori.book.repository;

import com.shiori.book.entity.Book;
import com.shiori.genre.repository.GenreRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@Transactional
class BookCleanupRepositoryTest {

    private final BookCleanupRepository cleanupRepository;
    private final BookRepository bookRepository;
    private final GenreRepository genreRepository;

    @Autowired
    BookCleanupRepositoryTest(
            BookCleanupRepository cleanupRepository,
            BookRepository bookRepository,
            GenreRepository genreRepository
    ) {
        this.cleanupRepository = cleanupRepository;
        this.bookRepository = bookRepository;
        this.genreRepository = genreRepository;
    }

    @Test
    void findsAuthorAndContentsCandidates() {
        Book book = createBook("지은이: 작가", "&lt;책소개&gt;");

        var author = cleanupRepository.findAuthorCandidates().stream()
                .filter(candidate -> candidate.getId().equals(book.getId()))
                .findFirst()
                .orElseThrow();
        var contents = cleanupRepository.findContentsCandidates().stream()
                .filter(candidate -> candidate.getId().equals(book.getId()))
                .findFirst()
                .orElseThrow();

        assertThat(author.getAuthor()).isEqualTo("지은이: 작가");
        assertThat(author.getIsbn()).isEqualTo(book.getIsbn());
        assertThat(author.getTitle()).isEqualTo(book.getTitle());
        assertThat(contents.getContents()).isEqualTo("&lt;책소개&gt;");
    }

    @Test
    void updatesOnlyUnchangedAuthor() {
        Book book = createBook("지은이: 작가", "책소개");
        Long bookId = book.getId();

        assertThat(cleanupRepository.updateAuthorIfUnchanged(
                bookId, "지은이: 작가", "작가"
        )).isEqualTo(1);
        assertThat(cleanupRepository.updateAuthorIfUnchanged(
                bookId, "지은이: 작가", "덮어쓰기"
        )).isZero();

        Book saved = bookRepository.findById(bookId).orElseThrow();
        assertThat(saved.getAuthor()).isEqualTo("작가");
        assertThat(saved.getContents()).isEqualTo("책소개");
        assertThat(saved.getReviewCount()).isZero();
    }

    @Test
    void updatesOnlyUnchangedContents() {
        Book book = createBook("작가", "&lt;책소개&gt;");
        Long bookId = book.getId();

        assertThat(cleanupRepository.updateContentsIfUnchanged(
                bookId, "&lt;책소개&gt;", "<책소개>"
        )).isEqualTo(1);
        assertThat(cleanupRepository.updateContentsIfUnchanged(
                bookId, "&lt;책소개&gt;", "덮어쓰기"
        )).isZero();

        Book saved = bookRepository.findById(bookId).orElseThrow();
        assertThat(saved.getContents()).isEqualTo("<책소개>");
        assertThat(saved.getAuthor()).isEqualTo("작가");
    }

    @Test
    void comparesNullValuesSafely() {
        Book book = createBook(null, null);
        Long bookId = book.getId();

        assertThat(cleanupRepository.updateAuthorIfUnchanged(
                bookId, null, "작가"
        )).isEqualTo(1);
        assertThat(cleanupRepository.updateContentsIfUnchanged(
                bookId, null, "책소개"
        )).isEqualTo(1);

        assertThat(cleanupRepository.updateAuthorIfUnchanged(
                bookId, null, "덮어쓰기"
        )).isZero();
        assertThat(cleanupRepository.updateContentsIfUnchanged(
                bookId, null, "덮어쓰기"
        )).isZero();
    }

    private Book createBook(String author, String contents) {
        String isbn = "cleanup-" + UUID.randomUUID()
                .toString()
                .substring(0, 8);

        return bookRepository.saveAndFlush(Book.create(
                isbn,
                "정제 테스트 도서",
                author,
                null,
                null,
                contents,
                null,
                genreRepository.findByCode((short) 8).orElseThrow()
        ));
    }
}
