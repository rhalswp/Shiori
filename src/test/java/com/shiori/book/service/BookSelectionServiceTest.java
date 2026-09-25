package com.shiori.book.service;

import com.shiori.book.entity.Book;
import com.shiori.book.repository.BookRepository;
import com.shiori.global.exception.BusinessException;
import com.shiori.global.exception.ErrorCode;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class BookSelectionServiceTest {

    private BookRepository bookRepository;
    private BookSelectionService service;

    @BeforeEach
    void setUp() {
        bookRepository = mock(BookRepository.class);
        service = new BookSelectionService(bookRepository);
    }

    @Test
    void findsSavedBook() {
        Book book = mock(Book.class);

        when(bookRepository.findById(101L))
                .thenReturn(Optional.of(book));

        Book result = service.resolve(101L, null);

        assertSame(book, result);
    }

    @Test
    void allowsNoBook() {
        Book result = service.resolve(null, null);

        assertNull(result);
        verifyNoInteractions(bookRepository);
    }

    @Test
    void rejectsInvalidBookId() {
        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> service.resolve(0L, null)
        );

        assertEquals(
                ErrorCode.INVALID_INPUT,
                exception.getErrorCode()
        );

        verifyNoInteractions(bookRepository);
    }

    @Test
    void rejectsUnknownBook() {
        when(bookRepository.findById(999L))
                .thenReturn(Optional.empty());

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> service.resolve(999L, null)
        );

        assertEquals(
                ErrorCode.BOOK_NOT_FOUND,
                exception.getErrorCode()
        );
    }

    @Test
    void rejectsIsbnSelection() {
        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> service.resolve(
                        null,
                        "9788954699914"
                )
        );

        assertEquals(
                ErrorCode.INVALID_INPUT,
                exception.getErrorCode()
        );

        assertEquals(
                "리뷰에서는 저장된 도서 ID를 선택해 주세요.",
                exception.getFields().get("isbn")
        );

        verifyNoInteractions(bookRepository);
    }
}