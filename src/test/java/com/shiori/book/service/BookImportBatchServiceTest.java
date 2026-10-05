package com.shiori.book.service;

import com.shiori.book.client.LibraryNaruException;
import com.shiori.book.dto.BookImportBatchResult;
import com.shiori.book.dto.BookImportEntry;
import com.shiori.book.dto.BookImportManifest;
import com.shiori.book.dto.BookImportResult;
import com.shiori.book.dto.BookImportStatus;
import com.shiori.book.support.BookImportManifestReader;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;

import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class BookImportBatchServiceTest {

    private static final String FIRST_ISBN = "9788937460449";
    private static final String SECOND_ISBN = "9788937460456";

    private BookImportManifestReader manifestReader;
    private BookImportService importService;
    private BookImportBatchService service;
    private Path path;

    @BeforeEach
    void setUp() {
        manifestReader = mock(BookImportManifestReader.class);
        importService = mock(BookImportService.class);
        service = new BookImportBatchService(
                manifestReader,
                importService
        );
        path = Path.of("books.json");
    }

    @Test
    void recordsCreatedAndExistingBooks() {
        BookImportManifest manifest = new BookImportManifest(
                1,
                List.of(
                        entry(FIRST_ISBN),
                        entry(SECOND_ISBN)
                )
        );

        when(manifestReader.read(path)).thenReturn(manifest);
        when(importService.importBook(FIRST_ISBN))
                .thenReturn(new BookImportResult(100L, true));
        when(importService.importBook(SECOND_ISBN))
                .thenReturn(new BookImportResult(200L, false));

        BookImportBatchResult result = service.importFile(path);

        assertAll(
                () -> assertEquals(2, result.items().size()),
                () -> assertEquals(
                        1L,
                        result.count(BookImportStatus.CREATED)
                ),
                () -> assertEquals(
                        1L,
                        result.count(BookImportStatus.EXISTING)
                ),
                () -> assertEquals(
                        100L,
                        result.items().get(0).bookId()
                ),
                () -> assertEquals(
                        200L,
                        result.items().get(1).bookId()
                )
        );
    }

    @Test
    void skipsDuplicateNormalizedIsbn() {
        BookImportManifest manifest = new BookImportManifest(
                1,
                List.of(
                        entry(FIRST_ISBN),
                        entry("978-89-374-6044-9")
                )
        );

        when(manifestReader.read(path)).thenReturn(manifest);
        when(importService.importBook(FIRST_ISBN))
                .thenReturn(new BookImportResult(100L, true));

        BookImportBatchResult result = service.importFile(path);

        assertEquals(1L, result.count(BookImportStatus.CREATED));
        assertEquals(1L, result.count(BookImportStatus.DUPLICATE));

        verify(importService).importBook(FIRST_ISBN);
        verifyNoMoreInteractions(importService);
    }

    @Test
    void continuesAfterInvalidIsbn() {
        BookImportManifest manifest = new BookImportManifest(
                1,
                List.of(
                        entry("invalid"),
                        entry(FIRST_ISBN)
                )
        );

        when(manifestReader.read(path)).thenReturn(manifest);
        when(importService.importBook(FIRST_ISBN))
                .thenReturn(new BookImportResult(100L, true));

        BookImportBatchResult result = service.importFile(path);

        assertEquals(1L, result.count(BookImportStatus.FAILED));
        assertEquals(1L, result.count(BookImportStatus.CREATED));

        verify(importService).importBook(FIRST_ISBN);
        verifyNoMoreInteractions(importService);
    }

    @Test
    void continuesAfterBookImportFails() {
        BookImportManifest manifest = new BookImportManifest(
                1,
                List.of(
                        entry(FIRST_ISBN),
                        entry(SECOND_ISBN)
                )
        );

        when(manifestReader.read(path)).thenReturn(manifest);
        when(importService.importBook(FIRST_ISBN))
                .thenThrow(new IllegalArgumentException(
                        "도서 표지가 없습니다."
                ));
        when(importService.importBook(SECOND_ISBN))
                .thenReturn(new BookImportResult(200L, true));

        BookImportBatchResult result = service.importFile(path);

        assertEquals(1L, result.count(BookImportStatus.FAILED));
        assertEquals(1L, result.count(BookImportStatus.CREATED));
        assertEquals(
                "도서 표지가 없습니다.",
                result.items().getFirst().message()
        );
    }

    @Test
    void hidesUnexpectedExceptionDetails() {
        BookImportManifest manifest = new BookImportManifest(
                1,
                List.of(entry(FIRST_ISBN))
        );

        when(manifestReader.read(path)).thenReturn(manifest);
        when(importService.importBook(FIRST_ISBN))
                .thenThrow(new IllegalStateException(
                        "비공개 연결 정보"
                ));

        BookImportBatchResult result = service.importFile(path);

        assertEquals(1L, result.count(BookImportStatus.FAILED));
        assertEquals(
                "도서 조회 또는 저장 중 오류가 발생했습니다.",
                result.items().getFirst().message()
        );
        assertNull(result.items().getFirst().bookId());
    }

    @Test
    void stopsBeforeImportWhenManifestIsInvalid() {
        when(manifestReader.read(path))
                .thenThrow(new IllegalArgumentException(
                        "잘못된 목록"
                ));

        assertThrows(
                IllegalArgumentException.class,
                () -> service.importFile(path)
        );

        verifyNoInteractions(importService);
    }

    @Test
    void recordsSafeApiFailureAndContinues() {
        when(manifestReader.read(path)).thenReturn(new BookImportManifest(
                1, List.of(entry(FIRST_ISBN), entry(SECOND_ISBN))
        ));
        when(importService.importBook(FIRST_ISBN)).thenThrow(
                new LibraryNaruException("도서관 정보나루 API 호출 한도를 초과했습니다.")
        );
        when(importService.importBook(SECOND_ISBN))
                .thenReturn(new BookImportResult(200L, false));

        BookImportBatchResult result = service.importFile(path);

        assertEquals(2, result.items().size());
        assertEquals(1L, result.count(BookImportStatus.FAILED));
        assertEquals(1L, result.count(BookImportStatus.EXISTING));
        assertEquals("도서관 정보나루 API 호출 한도를 초과했습니다.",
                result.items().getFirst().message());
    }

    @Test
    void recordsDatabaseFailureWithoutConnectionDetails() {
        when(manifestReader.read(path)).thenReturn(new BookImportManifest(
                1, List.of(entry(FIRST_ISBN))
        ));
        when(importService.importBook(FIRST_ISBN)).thenThrow(
                new DataIntegrityViolationException("비공개 DB 정보")
        );

        BookImportBatchResult result = service.importFile(path);

        assertEquals(1L, result.count(BookImportStatus.FAILED));
        assertEquals("도서 DB 저장 중 오류가 발생했습니다.",
                result.items().getFirst().message());
    }

    private BookImportEntry entry(String isbn) {
        return new BookImportEntry(isbn, "목록 확인용 제목");
    }
}
