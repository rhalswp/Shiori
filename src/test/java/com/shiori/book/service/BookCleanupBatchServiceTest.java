package com.shiori.book.service;

import com.shiori.book.repository.BookCleanupRepository;
import com.shiori.book.support.LibraryNaruBookMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

@ExtendWith(OutputCaptureExtension.class)
class BookCleanupBatchServiceTest {

    private final BookCleanupRepository repository = mock(BookCleanupRepository.class);
    private final BookAuthorCleanupService authors = mock(BookAuthorCleanupService.class);
    private final BookContentsCleanupService contents = mock(BookContentsCleanupService.class);
    private final BookCleanupBatchService service = new BookCleanupBatchService(
            repository, authors, contents, new LibraryNaruBookMapper()
    );

    @Test
    void printsChangedAuthorsAndSummaryWithoutWriting(CapturedOutput output) {
        var changed = authorCandidate(514L, "지은이: 한스 로슬링,옮긴이: 이창신");
        var unchanged = authorCandidate(515L, "한스 로슬링");
        var missing = authorCandidate(516L, null);
        when(repository.findAuthorCandidates()).thenReturn(
                List.of(changed, unchanged, missing)
        );

        service.previewAuthors();

        assertThat(output.getOut()).contains(
                "기존=지은이: 한스 로슬링,옮긴이: 이창신, 정제=한스 로슬링",
                "전체=3, 변경 대상=1, DB 변경 없음"
        );
        verify(repository).findAuthorCandidates();
        verifyNoMoreInteractions(repository);
        verifyNoInteractions(authors, contents);
    }

    @Test
    void delegatesEachAuthorAndPreservesResultLogs(CapturedOutput output) {
        var changed = authorCandidate(1L, "지은이: 한강");
        var unchanged = authorCandidate(2L, "한강");
        when(repository.findAuthorCandidates()).thenReturn(List.of(changed, unchanged));
        when(authors.clean(1L, "지은이: 한강")).thenReturn(true);

        service.cleanAuthors();

        verify(authors).clean(1L, "지은이: 한강");
        verify(authors).clean(2L, "한강");
        assertThat(output.getOut()).contains(
                "저자 정제 반영: bookId=1",
                "기존=지은이: 한강, 정제=한강",
                "저자 정제 완료: 반영=1, 제외·변경 없음=1"
        );
        verifyNoInteractions(contents);
    }

    @Test
    void delegatesEachContentsAndPreservesResultLogs(CapturedOutput output) {
        var changed = mock(BookCleanupRepository.ContentsCandidate.class);
        var unchanged = mock(BookCleanupRepository.ContentsCandidate.class);
        when(changed.getId()).thenReturn(1L);
        when(changed.getTitle()).thenReturn("도서");
        when(changed.getContents()).thenReturn("&amp;");
        when(unchanged.getId()).thenReturn(2L);
        when(unchanged.getContents()).thenReturn("직접 채운 소개");
        when(repository.findContentsCandidates()).thenReturn(List.of(changed, unchanged));
        when(contents.clean(1L, "&amp;")).thenReturn(true);

        service.cleanContents();

        verify(contents).clean(1L, "&amp;");
        verify(contents).clean(2L, "직접 채운 소개");
        assertThat(output.getOut()).contains(
                "책소개 정제 반영: bookId=1, title=도서",
                "책소개 정제 완료: 반영=1, 제외·변경 없음=1"
        );
        verifyNoInteractions(authors);
    }

    private BookCleanupRepository.AuthorCandidate authorCandidate(Long id, String author) {
        var candidate = mock(BookCleanupRepository.AuthorCandidate.class);
        when(candidate.getId()).thenReturn(id);
        when(candidate.getIsbn()).thenReturn("9788934933878");
        when(candidate.getTitle()).thenReturn("도서");
        when(candidate.getAuthor()).thenReturn(author);
        return candidate;
    }
}
