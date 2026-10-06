package com.shiori.book.service;

import com.shiori.book.client.LibraryNaruClient;
import com.shiori.book.dto.BookImportData;
import com.shiori.book.dto.BookImportResult;
import com.shiori.book.dto.response.LibraryNaruBookResponse;
import com.shiori.book.support.LibraryNaruBookMapper;
import org.hibernate.exception.ConstraintViolationException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;

import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;

class BookImportServiceTest {

    private static final String ISBN = "9788937460449";

    private LibraryNaruClient client;
    private LibraryNaruBookMapper mapper;
    private BookImportPersistenceService persistenceService;
    private BookImportService service;

    @BeforeEach
    void setUp() {
        client = mock(LibraryNaruClient.class);
        mapper = mock(LibraryNaruBookMapper.class);
        persistenceService = mock(BookImportPersistenceService.class);

        service = new BookImportService(
                client,
                mapper,
                persistenceService
        );
    }

    @Test
    void importsMatchingBook() {
        LibraryNaruBookResponse source = source(ISBN);
        BookImportData data = importData();
        BookImportResult expected = new BookImportResult(100L, true);

        when(client.findByIsbn(ISBN))
                .thenReturn(Optional.of(source));
        when(mapper.map(ISBN, source)).thenReturn(data);
        when(persistenceService.save(data)).thenReturn(expected);

        BookImportResult result =
                service.importBook("978-89-374-6044-9");

        assertSame(expected, result);

        verify(client).findByIsbn(ISBN);
        verify(mapper).map(ISBN, source);
        verify(persistenceService).save(data);
    }

    @Test
    void returnsExistingBookWithoutCallingExternalApi() {
        BookImportResult existing = new BookImportResult(200L, false);
        when(persistenceService.findExistingAndRequestIndex(ISBN)).thenReturn(Optional.of(existing));

        assertSame(existing, service.importBook("978-89-374-6044-9"));

        verify(persistenceService).findExistingAndRequestIndex(ISBN);
        verifyNoMoreInteractions(persistenceService);
        verifyNoInteractions(client, mapper);
    }

    @Test
    void failsWhenSearchResultIsEmpty() {
        when(client.findByIsbn(ISBN)).thenReturn(Optional.empty());

        assertThrows(
                IllegalArgumentException.class,
                () -> service.importBook(ISBN)
        );

        verifyNoInteractions(mapper);
        verify(persistenceService).findExistingAndRequestIndex(ISBN);
        verifyNoMoreInteractions(persistenceService);
    }

    @Test
    void retriesOnceForIsbnUniqueConflict() {
        LibraryNaruBookResponse source = source(ISBN);
        BookImportData data = importData();

        DataIntegrityViolationException conflict =
                integrityFailure("23505", "ux_books_isbn");
        BookImportResult existing = new BookImportResult(200L, false);

        when(client.findByIsbn(ISBN))
                .thenReturn(Optional.of(source));
        when(mapper.map(ISBN, source)).thenReturn(data);
        when(persistenceService.save(data))
                .thenThrow(conflict)
                .thenReturn(existing);

        assertSame(existing, service.importBook(ISBN));

        verify(persistenceService, times(2)).save(data);
    }

    @Test
    void doesNotRetryOtherConstraints() {
        LibraryNaruBookResponse source = source(ISBN);
        BookImportData data = importData();

        DataIntegrityViolationException failure =
                integrityFailure("23503", "books_genre_id_fkey");

        when(client.findByIsbn(ISBN))
                .thenReturn(Optional.of(source));
        when(mapper.map(ISBN, source)).thenReturn(data);
        when(persistenceService.save(data)).thenThrow(failure);

        assertSame(
                failure,
                assertThrows(
                        DataIntegrityViolationException.class,
                        () -> service.importBook(ISBN)
                )
        );

        verify(persistenceService).save(data);
    }

    @Test
    void stopsAfterSecondSaveFails() {
        LibraryNaruBookResponse source = source(ISBN);
        BookImportData data = importData();

        DataIntegrityViolationException conflict =
                integrityFailure("23505", "ux_books_isbn");

        when(client.findByIsbn(ISBN))
                .thenReturn(Optional.of(source));
        when(mapper.map(ISBN, source)).thenReturn(data);
        when(persistenceService.save(data)).thenThrow(conflict);

        assertThrows(
                DataIntegrityViolationException.class,
                () -> service.importBook(ISBN)
        );

        verify(persistenceService, times(2)).save(data);
    }

    @Test
    void rejectsInvalidIsbnBeforeCallingDependencies() {
        assertThrows(
                IllegalArgumentException.class,
                () -> service.importBook("invalid")
        );

        verifyNoInteractions(client, mapper, persistenceService);
    }

    private DataIntegrityViolationException integrityFailure(
            String sqlState,
            String constraintName
    ) {
        SQLException sqlException =
                new SQLException("테스트 DB 오류", sqlState);

        ConstraintViolationException cause =
                new ConstraintViolationException(
                        "테스트 제약 위반",
                        sqlException,
                        constraintName
                );

        return new DataIntegrityViolationException(
                "테스트 저장 실패",
                cause
        );
    }

    private LibraryNaruBookResponse source(String isbn) {
        return new LibraryNaruBookResponse(
                isbn,
                "테스트 도서",
                "테스트 저자",
                "테스트 출판사",
                "2020-01-31",
                "853",
                "도서 소개",
                "https://example.com/cover.jpg"
        );
    }

    private BookImportData importData() {
        return new BookImportData(
                ISBN,
                "테스트 도서",
                "테스트 저자",
                "테스트 출판사",
                "https://example.com/cover.jpg",
                "도서 소개",
                LocalDate.of(2020, 1, 31),
                "8",
                "도서 목차"
        );
    }
}
