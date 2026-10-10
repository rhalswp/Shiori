package com.shiori.book.service;

import com.shiori.book.entity.Book;
import com.shiori.book.entity.ShelfStatus;
import com.shiori.book.entity.UserBook;
import com.shiori.book.event.BookReportChangedEvent;
import com.shiori.book.repository.BookRepository;
import com.shiori.book.repository.BookStatsRepository;
import com.shiori.book.repository.UserBookRepository;
import com.shiori.global.exception.BusinessException;
import com.shiori.global.exception.ErrorCode;
import com.shiori.search.entity.SearchDocumentType;
import com.shiori.search.service.SearchIndexTaskEnqueueService;
import com.shiori.user.entity.User;
import com.shiori.user.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class BookWishServiceTest {

    private UserRepository userRepository;
    private BookRepository bookRepository;
    private UserBookRepository userBookRepository;
    private BookStatsRepository bookStatsRepository;
    private SearchIndexTaskEnqueueService indexTaskService;
    private ApplicationEventPublisher eventPublisher;
    private BookWishService service;

    private User user;
    private Book book;

    @BeforeEach
    void setUp() {
        userRepository = mock(UserRepository.class);
        bookRepository = mock(BookRepository.class);
        userBookRepository =
                mock(UserBookRepository.class);
        bookStatsRepository =
                mock(BookStatsRepository.class);
        indexTaskService =
                mock(SearchIndexTaskEnqueueService.class);
        eventPublisher =
                mock(ApplicationEventPublisher.class);

        service = new BookWishService(
                userRepository,
                bookRepository,
                userBookRepository,
                bookStatsRepository,
                indexTaskService,
                eventPublisher
        );

        user = mock(User.class);
        book = mock(Book.class);

        when(userRepository.findByIdForUpdate(1L))
                .thenReturn(Optional.of(user));
        when(user.getDeletedAt()).thenReturn(null);
        when(bookRepository.findForUpdate(2L))
                .thenReturn(Optional.of(book));
    }

    @Test
    void addsWish() {
        when(userBookRepository.findForUpdate(1L, 2L))
                .thenReturn(Optional.empty());

        service.save(1L, 2L);

        ArgumentCaptor<UserBook> captor =
                ArgumentCaptor.forClass(UserBook.class);

        verify(userBookRepository).save(
                captor.capture()
        );

        UserBook saved = captor.getValue();

        assertEquals(user, saved.getUser());
        assertEquals(book, saved.getBook());
        assertEquals(
                ShelfStatus.WISH,
                saved.getShelfStatus()
        );

        verify(bookStatsRepository)
                .incrementWishCount(2L);
        verify(indexTaskService).enqueue(
                SearchDocumentType.BOOK,
                2L
        );
        verify(eventPublisher).publishEvent(
                new BookReportChangedEvent(2L)
        );
    }

    @Test
    void keepsWish() {
        UserBook userBook = mock(UserBook.class);

        when(userBookRepository.findForUpdate(1L, 2L))
                .thenReturn(Optional.of(userBook));
        when(userBook.getShelfStatus())
                .thenReturn(ShelfStatus.WISH);

        service.save(1L, 2L);

        verify(userBookRepository, never())
                .save(org.mockito.ArgumentMatchers.any());

        verifyNoInteractions(
                bookStatsRepository,
                indexTaskService,
                eventPublisher
        );
    }

    @Test
    void rejectsReadBook() {
        UserBook userBook = mock(UserBook.class);

        when(userBookRepository.findForUpdate(1L, 2L))
                .thenReturn(Optional.of(userBook));
        when(userBook.getShelfStatus())
                .thenReturn(ShelfStatus.READ);

        BusinessException exception =
                assertThrows(
                        BusinessException.class,
                        () -> service.save(1L, 2L)
                );

        assertSame(
                ErrorCode.ALREADY_READ,
                exception.getErrorCode()
        );

        verifyNoInteractions(
                bookStatsRepository,
                indexTaskService,
                eventPublisher
        );
    }

    @Test
    void removesWish() {
        UserBook userBook = mock(UserBook.class);

        when(userBookRepository.findForUpdate(1L, 2L))
                .thenReturn(Optional.of(userBook));
        when(userBook.getShelfStatus())
                .thenReturn(ShelfStatus.WISH);

        service.remove(1L, 2L);

        verify(userBookRepository).delete(userBook);
        verify(bookStatsRepository)
                .decrementWishCountIfPositive(2L);
        verify(indexTaskService).enqueue(
                SearchDocumentType.BOOK,
                2L
        );
        verify(eventPublisher).publishEvent(
                new BookReportChangedEvent(2L)
        );
    }

    @Test
    void ignoresMissingWish() {
        when(userBookRepository.findForUpdate(1L, 2L))
                .thenReturn(Optional.empty());

        service.remove(1L, 2L);

        verify(userBookRepository, never())
                .delete(
                        org.mockito.ArgumentMatchers.any()
                );

        verifyNoInteractions(
                bookStatsRepository,
                indexTaskService,
                eventPublisher
        );
    }

    @Test
    void keepsReadBookOnRemove() {
        UserBook userBook = mock(UserBook.class);

        when(userBookRepository.findForUpdate(1L, 2L))
                .thenReturn(Optional.of(userBook));
        when(userBook.getShelfStatus())
                .thenReturn(ShelfStatus.READ);

        service.remove(1L, 2L);

        verify(userBookRepository, never())
                .delete(
                        org.mockito.ArgumentMatchers.any()
                );

        verifyNoInteractions(
                bookStatsRepository,
                indexTaskService,
                eventPublisher
        );
    }
}