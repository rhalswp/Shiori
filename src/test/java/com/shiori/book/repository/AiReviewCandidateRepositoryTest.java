package com.shiori.book.repository;

import com.shiori.book.entity.Book;
import com.shiori.book.entity.BookAnalysisStatus;
import com.shiori.genre.repository.GenreRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@Transactional
class AiReviewCandidateRepositoryTest {

    private final BookRepository bookRepository;
    private final GenreRepository genreRepository;

    @Autowired
    AiReviewCandidateRepositoryTest(
            BookRepository bookRepository,
            GenreRepository genreRepository
    ) {
        this.bookRepository = bookRepository;
        this.genreRepository = genreRepository;
    }

    @Test
    void selectsOnlyRequestedStatuses() {
        Book pending = createBook(BookAnalysisStatus.PENDING);
        Book failed = createBook(BookAnalysisStatus.FAILED);
        Book processing = createBook(BookAnalysisStatus.PROCESSING);
        Book completed = createBook(BookAnalysisStatus.COMPLETED);

        var pendingIds = bookRepository.findAiReviewCandidateIds(
                List.of(BookAnalysisStatus.PENDING),
                Pageable.unpaged()
        );

        assertThat(pendingIds)
                .contains(pending.getId())
                .doesNotContain(
                        failed.getId(),
                        processing.getId(),
                        completed.getId()
                );

        var failedIds = bookRepository.findAiReviewCandidateIds(
                List.of(BookAnalysisStatus.FAILED),
                Pageable.unpaged()
        );

        assertThat(failedIds)
                .contains(failed.getId())
                .doesNotContain(
                        pending.getId(),
                        processing.getId(),
                        completed.getId()
                );
    }

    @Test
    void limitsCandidatesAndOrdersByIdAscending() {
        createBook(BookAnalysisStatus.PENDING);
        createBook(BookAnalysisStatus.PENDING);
        createBook(BookAnalysisStatus.PENDING);

        var allIds = bookRepository.findAiReviewCandidateIds(
                List.of(BookAnalysisStatus.PENDING),
                Pageable.unpaged()
        );

        var limitedIds = bookRepository.findAiReviewCandidateIds(
                List.of(BookAnalysisStatus.PENDING),
                PageRequest.of(0, 2)
        );

        assertThat(allIds).isSorted();
        assertThat(limitedIds)
                .hasSize(2)
                .containsExactlyElementsOf(allIds.subList(0, 2));
    }

    private Book createBook(BookAnalysisStatus status) {
        String suffix = UUID.randomUUID()
                .toString()
                .substring(0, 8);

        Book book = Book.create(
                "candidate-" + suffix,
                "AI 후보 테스트 도서",
                "테스트 저자",
                null,
                null,
                "테스트 책소개",
                null,
                genreRepository.findByCode((short) 8).orElseThrow()
        );

        if (status != BookAnalysisStatus.PENDING) {
            book.startAiAnalysis();

            if (status == BookAnalysisStatus.FAILED) {
                book.failAiAnalysis("테스트 실패");
            } else if (status == BookAnalysisStatus.COMPLETED) {
                book.completeAiAnalysis();
            }
        }

        return bookRepository.saveAndFlush(book);
    }
}