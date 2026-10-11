package com.shiori.book.service;

import com.shiori.book.entity.Book;
import com.shiori.book.entity.ShelfStatus;
import com.shiori.book.entity.UserBook;
import com.shiori.book.event.BookReadCompletedEvent;
import com.shiori.book.repository.BookStatsRepository;
import com.shiori.book.repository.UserBookRepository;
import com.shiori.search.entity.SearchDocumentType;
import com.shiori.search.service.SearchIndexTaskEnqueueService;
import com.shiori.user.entity.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;

import java.time.OffsetDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class BookReadServiceTest {

    private UserBookRepository userBookRepository;
    private BookStatsRepository bookStatsRepository;
    private SearchIndexTaskEnqueueService indexTaskService;
    private ApplicationEventPublisher eventPublisher;
    private BookReadService bookReadService;

    private User user;
    private Book book;
    private OffsetDateTime readAt;

    @BeforeEach
    void setUp() {
        userBookRepository =
                mock(UserBookRepository.class);
        bookStatsRepository =
                mock(BookStatsRepository.class);
        indexTaskService =
                mock(SearchIndexTaskEnqueueService.class);
        eventPublisher =
                mock(ApplicationEventPublisher.class);

        bookReadService = new BookReadService(
                userBookRepository,
                bookStatsRepository,
                indexTaskService,
                eventPublisher
        );

        user = mock(User.class);
        book = mock(Book.class);
        readAt = OffsetDateTime.now();

        when(user.getId()).thenReturn(1L);
        when(book.getId()).thenReturn(2L);
    }

    @Test
    void addsReadBook() {
        when(userBookRepository.findForUpdate(1L, 2L))
                .thenReturn(Optional.empty());

        UserBook result = bookReadService.markRead(
                user,
                book,
                readAt
        );

        ArgumentCaptor<UserBook> captor =
                ArgumentCaptor.forClass(UserBook.class);

        verify(userBookRepository).save(
                captor.capture()
        );

        UserBook saved = captor.getValue();

        assertSame(saved, result);
        assertEquals(user, saved.getUser());
        assertEquals(book, saved.getBook());
        assertEquals(
                ShelfStatus.READ,
                saved.getShelfStatus()
        );
        assertEquals(readAt, saved.getReadAt());

        verify(bookStatsRepository)
                .incrementReadCount(2L);

        verify(indexTaskService).enqueue(
                SearchDocumentType.BOOK,
                2L
        );

        verify(eventPublisher).publishEvent(
                new BookReadCompletedEvent(1L, 2L)
        );
    }

    @Test
    void changesWishToRead() {
        UserBook userBook = mock(UserBook.class);

        when(userBookRepository.findForUpdate(1L, 2L))
                .thenReturn(Optional.of(userBook));
        when(userBook.getShelfStatus())
                .thenReturn(ShelfStatus.WISH);
        when(userBook.markRead(readAt))
                .thenReturn(true);

        UserBook result = bookReadService.markRead(
                user,
                book,
                readAt
        );

        assertSame(userBook, result);

        verify(bookStatsRepository)
                .incrementReadCount(2L);
        verify(bookStatsRepository)
                .decrementWishCountIfPositive(2L);

        verify(indexTaskService).enqueue(
                SearchDocumentType.BOOK,
                2L
        );

        verify(eventPublisher).publishEvent(
                new BookReadCompletedEvent(1L, 2L)
        );
    }

    @Test
    void keepsReadBook() {
        UserBook userBook = mock(UserBook.class);

        when(userBookRepository.findForUpdate(1L, 2L))
                .thenReturn(Optional.of(userBook));
        when(userBook.getShelfStatus())
                .thenReturn(ShelfStatus.READ);
        when(userBook.markRead(readAt))
                .thenReturn(false);

        UserBook result = bookReadService.markRead(
                user,
                book,
                readAt
        );

        assertSame(userBook, result);

        verify(bookStatsRepository, never())
                .incrementReadCount(2L);
        verify(bookStatsRepository, never())
                .decrementWishCountIfPositive(2L);

        verifyNoInteractions(indexTaskService);
        verifyNoInteractions(eventPublisher);
    }
}