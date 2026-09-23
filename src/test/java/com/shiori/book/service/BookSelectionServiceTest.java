package com.shiori.book.service;

import com.shiori.book.entity.Book;
import com.shiori.book.external.NationalLibraryBook;
import com.shiori.book.external.NationalLibraryClient;
import com.shiori.book.repository.BookRepository;
import com.shiori.genre.entity.Genre;
import com.shiori.genre.repository.GenreRepository;
import com.shiori.global.exception.BusinessException;
import com.shiori.global.exception.ErrorCode;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;

class BookSelectionServiceTest {

    private BookRepository bookRepository;
    private GenreRepository genreRepository;
    private NationalLibraryClient libraryClient;
    private BookSelectionService service;

    @BeforeEach
    void setUp() {
        bookRepository =
                mock(BookRepository.class);
        genreRepository =
                mock(GenreRepository.class);
        libraryClient =
                mock(NationalLibraryClient.class);

        service = new BookSelectionService(
                bookRepository,
                genreRepository,
                libraryClient
        );
    }

    @Test
    void returnsExistingBookById() {
        Book book = mock(Book.class);

        when(bookRepository.findById(101L))
                .thenReturn(Optional.of(book));

        Book result = service.resolve(
                101L,
                null
        );

        assertSame(book, result);
        verifyNoInteractions(libraryClient);
    }

    @Test
    void returnsExistingBookByIsbn() {
        Book book = mock(Book.class);

        when(bookRepository.findByIsbn(
                "9788954699914"
        )).thenReturn(Optional.of(book));

        Book result = service.resolve(
                null,
                "978-89-5469-991-4"
        );

        assertSame(book, result);
        verifyNoInteractions(libraryClient);
    }

    @Test
    void savesExternalBook() {
        String isbn = "9788954699914";

        NationalLibraryBook external =
                new NationalLibraryBook(
                        isbn,
                        "데미안",
                        "헤르만 헤세",
                        "민음사",
                        "https://image.example/demian.jpg",
                        "8"
                );

        Genre genre = mock(Genre.class);
        Book savedBook = mock(Book.class);

        when(bookRepository.findByIsbn(isbn))
                .thenReturn(
                        Optional.empty(),
                        Optional.of(savedBook)
                );

        when(libraryClient.searchByIsbn(isbn))
                .thenReturn(List.of(external));

        when(genreRepository.findByCode(
                (short) 8
        )).thenReturn(Optional.of(genre));

        when(genre.getId()).thenReturn(9L);

        Book result = service.resolve(
                null,
                isbn
        );

        assertSame(savedBook, result);

        verify(bookRepository).insertIfAbsent(
                isbn,
                "데미안",
                "헤르만 헤세",
                "민음사",
                "https://image.example/demian.jpg",
                9L
        );
    }

    @Test
    void rejectsBookIdWithIsbn() {
        BusinessException exception =
                assertThrows(
                        BusinessException.class,
                        () -> service.resolve(
                                101L,
                                "9788954699914"
                        )
                );

        assertEquals(
                ErrorCode.INVALID_INPUT,
                exception.getErrorCode()
        );

        verifyNoInteractions(
                bookRepository,
                genreRepository,
                libraryClient
        );
    }

    @Test
    void rejectsInvalidIsbn() {
        BusinessException exception =
                assertThrows(
                        BusinessException.class,
                        () -> service.resolve(
                                null,
                                "123"
                        )
                );

        assertEquals(
                ErrorCode.INVALID_INPUT,
                exception.getErrorCode()
        );

        assertEquals(
                "ISBN은 10자리 또는 13자리여야 합니다.",
                exception.getFields().get("isbn")
        );
    }
}