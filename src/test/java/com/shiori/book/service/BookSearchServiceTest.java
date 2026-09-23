package com.shiori.book.service;

import com.shiori.book.dto.response.ExternalBookSearchResponse;
import com.shiori.book.entity.Book;
import com.shiori.book.external.NationalLibraryBook;
import com.shiori.book.external.NationalLibraryClient;
import com.shiori.book.repository.BookRepository;
import com.shiori.global.exception.BusinessException;
import com.shiori.global.exception.ErrorCode;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;

class BookSearchServiceTest {

    private NationalLibraryClient libraryClient;
    private BookRepository bookRepository;
    private BookSearchService bookSearchService;

    @BeforeEach
    void setUp() {
        libraryClient =
                mock(NationalLibraryClient.class);
        bookRepository =
                mock(BookRepository.class);

        bookSearchService = new BookSearchService(
                libraryClient,
                bookRepository
        );
    }

    @Test
    void returnsExternalBooksWithDatabaseIds() {
        NationalLibraryBook existing =
                new NationalLibraryBook(
                        "9788954699914",
                        "데미안",
                        "헤르만 헤세",
                        "민음사",
                        "https://image.example/demian.jpg",
                        "8"
                );

        NationalLibraryBook newBook =
                new NationalLibraryBook(
                        "9780000000002",
                        "새로운 책",
                        "새 작가",
                        "새 출판사",
                        null,
                        "8"
                );

        Book savedBook = mock(Book.class);

        when(savedBook.getIsbn())
                .thenReturn("9788954699914");
        when(savedBook.getId())
                .thenReturn(101L);

        when(libraryClient.searchByTitle("데미안"))
                .thenReturn(
                        List.of(existing, newBook)
                );

        when(bookRepository.findAllByIsbnIn(
                Set.of(
                        "9788954699914",
                        "9780000000002"
                )
        )).thenReturn(List.of(savedBook));

        ExternalBookSearchResponse response =
                bookSearchService.searchExternal(
                        " 데미안 "
                );

        assertEquals(2, response.items().size());

        assertEquals(
                101L,
                response.items().get(0).bookId()
        );

        assertNull(
                response.items().get(1).bookId()
        );

        verify(libraryClient)
                .searchByTitle("데미안");
    }
    @Test
    void rejectsBlankKeyword() {
        BusinessException exception =
                assertThrows(
                        BusinessException.class,
                        () -> bookSearchService
                                .searchExternal(" ")
                );

        assertEquals(
                ErrorCode.INVALID_INPUT,
                exception.getErrorCode()
        );

        assertEquals(
                "검색어를 입력해 주세요.",
                exception.getFields().get("keyword")
        );

        verifyNoInteractions(
                libraryClient,
                bookRepository
        );
    }

    @Test
    void returnsEmptySearchResult() {
        when(libraryClient.searchByTitle("없는 책"))
                .thenReturn(List.of());

        ExternalBookSearchResponse response =
                bookSearchService.searchExternal(
                        "없는 책"
                );

        assertEquals(
                List.of(),
                response.items()
        );

        verifyNoInteractions(bookRepository);
    }
}
