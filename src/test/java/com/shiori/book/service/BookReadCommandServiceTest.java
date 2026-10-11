package com.shiori.book.service;

import com.shiori.book.dto.response.BookReadResponse;
import com.shiori.book.entity.Book;
import com.shiori.book.entity.UserBook;
import com.shiori.book.repository.BookRepository;
import com.shiori.global.exception.BusinessException;
import com.shiori.global.exception.ErrorCode;
import com.shiori.user.entity.User;
import com.shiori.user.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.OffsetDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class BookReadCommandServiceTest {

    private UserRepository userRepository;
    private BookRepository bookRepository;
    private BookReadService bookReadService;
    private BookReadCommandService service;

    private User user;
    private Book book;

    @BeforeEach
    void setUp() {
        userRepository = mock(UserRepository.class);
        bookRepository = mock(BookRepository.class);
        bookReadService = mock(BookReadService.class);

        service = new BookReadCommandService(
                userRepository,
                bookRepository,
                bookReadService
        );

        user = mock(User.class);
        book = mock(Book.class);
    }

    @Test
    void marksBookAsRead() {
        OffsetDateTime readAt =
                OffsetDateTime.parse(
                        "2026-08-24T14:00:00+09:00"
                );

        UserBook userBook = mock(UserBook.class);

        when(userRepository.findByIdForUpdate(1L))
                .thenReturn(Optional.of(user));
        when(bookRepository.findForUpdate(2L))
                .thenReturn(Optional.of(book));
        when(bookReadService.markRead(
                any(User.class),
                any(Book.class),
                any(OffsetDateTime.class)
        )).thenReturn(userBook);
        when(userBook.getReadAt()).thenReturn(readAt);

        BookReadResponse result =
                service.markRead(1L, 2L);

        assertEquals(
                new BookReadResponse(
                        false,
                        true,
                        readAt
                ),
                result
        );

        verify(bookReadService).markRead(
                any(User.class),
                any(Book.class),
                any(OffsetDateTime.class)
        );
    }

    @Test
    void rejectsMissingUser() {
        when(userRepository.findByIdForUpdate(1L))
                .thenReturn(Optional.empty());

        BusinessException exception =
                assertThrows(
                        BusinessException.class,
                        () -> service.markRead(1L, 2L)
                );

        assertSame(
                ErrorCode.USER_NOT_FOUND,
                exception.getErrorCode()
        );

        verify(bookRepository, never())
                .findForUpdate(2L);
        verify(bookReadService, never())
                .markRead(any(), any(), any());
    }

    @Test
    void rejectsDeletedUser() {
        when(userRepository.findByIdForUpdate(1L))
                .thenReturn(Optional.of(user));
        when(user.getDeletedAt())
                .thenReturn(OffsetDateTime.now());

        BusinessException exception =
                assertThrows(
                        BusinessException.class,
                        () -> service.markRead(1L, 2L)
                );

        assertSame(
                ErrorCode.USER_NOT_FOUND,
                exception.getErrorCode()
        );

        verify(bookRepository, never())
                .findForUpdate(2L);
        verify(bookReadService, never())
                .markRead(any(), any(), any());
    }

    @Test
    void rejectsMissingBook() {
        when(userRepository.findByIdForUpdate(1L))
                .thenReturn(Optional.of(user));
        when(bookRepository.findForUpdate(2L))
                .thenReturn(Optional.empty());

        BusinessException exception =
                assertThrows(
                        BusinessException.class,
                        () -> service.markRead(1L, 2L)
                );

        assertSame(
                ErrorCode.BOOK_NOT_FOUND,
                exception.getErrorCode()
        );

        verify(bookReadService, never())
                .markRead(any(), any(), any());
    }
}