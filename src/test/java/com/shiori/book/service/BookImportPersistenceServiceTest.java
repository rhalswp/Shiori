package com.shiori.book.service;

import com.shiori.book.dto.BookImportData;
import com.shiori.book.dto.BookImportResult;
import com.shiori.book.entity.Book;
import com.shiori.book.repository.BookRepository;
import com.shiori.book.support.BookImportGenreResolver;
import com.shiori.genre.entity.Genre;
import com.shiori.search.entity.SearchDocumentType;
import com.shiori.search.event.SearchIndexTaskRequestedEvent;
import com.shiori.search.service.SearchIndexTaskEnqueueService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.context.ApplicationEventPublisher;

import java.time.LocalDate;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class BookImportPersistenceServiceTest {

    private BookRepository bookRepository;
    private BookImportGenreResolver genreResolver;
    private SearchIndexTaskEnqueueService indexTaskService;
    private ApplicationEventPublisher eventPublisher;
    private BookImportPersistenceService service;

    @BeforeEach
    void setUp() {
        bookRepository = mock(BookRepository.class);
        genreResolver = mock(BookImportGenreResolver.class);
        indexTaskService = mock(SearchIndexTaskEnqueueService.class);
        eventPublisher = mock(ApplicationEventPublisher.class);

        service = new BookImportPersistenceService(
                bookRepository,
                genreResolver,
                indexTaskService,
                eventPublisher
        );
    }

    @Test
    void savesNewBookAndRequestsIndex() {
        BookImportData data = importData();
        Genre genre = mock(Genre.class);
        Book saved = mock(Book.class);

        when(bookRepository.findByIsbn(data.isbn()))
                .thenReturn(Optional.empty());
        when(genreResolver.resolve("8"))
                .thenReturn(genre);
        when(saved.getId()).thenReturn(100L);
        when(bookRepository.saveAndFlush(any(Book.class)))
                .thenReturn(saved);

        BookImportResult result = service.save(data);

        assertEquals(100L, result.bookId());
        assertTrue(result.created());

        ArgumentCaptor<Book> captor =
                ArgumentCaptor.forClass(Book.class);

        verify(bookRepository).saveAndFlush(captor.capture());

        Book book = captor.getValue();

        assertAll(
                () -> assertEquals(data.isbn(), book.getIsbn()),
                () -> assertEquals(data.title(), book.getTitle()),
                () -> assertEquals(data.author(), book.getAuthor()),
                () -> assertEquals(data.publisher(), book.getPublisher()),
                () -> assertEquals(
                        data.thumbnailUrl(),
                        book.getThumbnailUrl()
                ),
                () -> assertEquals(data.contents(), book.getContents()),
                () -> assertEquals(
                        data.publishedAt(),
                        book.getPublishedAt()
                ),
                () -> assertSame(genre, book.getGenre()),
                () -> assertEquals(data.toc(), book.getToc()),
                () -> assertEquals(0, book.getReviewCount()),
                () -> assertEquals(0, book.getRatingCount()),
                () -> assertEquals(0, book.getRatingSum())
        );

        verify(indexTaskService).enqueue(
                SearchDocumentType.BOOK,
                100L
        );
        verify(eventPublisher).publishEvent(
                new SearchIndexTaskRequestedEvent(
                        SearchDocumentType.BOOK,
                        100L
                )
        );
    }

    @Test
    void findsExistingBookAndKeepsIndexRequest() {
        Book existing = mock(Book.class);
        when(existing.getId()).thenReturn(200L);
        when(bookRepository.findByIsbn("9788937460449")).thenReturn(Optional.of(existing));

        assertEquals(Optional.of(new BookImportResult(200L, false)),
                service.findExistingAndRequestIndex("9788937460449"));

        verify(bookRepository).findByIsbn("9788937460449");
        verifyNoMoreInteractions(bookRepository);
        verifyNoInteractions(genreResolver);
        verify(indexTaskService).enqueue(SearchDocumentType.BOOK, 200L);
        verify(eventPublisher).publishEvent(new SearchIndexTaskRequestedEvent(SearchDocumentType.BOOK, 200L));
    }

    @Test
    void doesNotRequestIndexForMissingBook() {
        when(bookRepository.findByIsbn("9788937460449")).thenReturn(Optional.empty());

        assertTrue(service.findExistingAndRequestIndex("9788937460449").isEmpty());
        verifyNoInteractions(indexTaskService, eventPublisher, genreResolver);
    }

    @Test
    void reusesExistingBookWithoutSavingOrResolvingGenre() {
        BookImportData data = importData();
        Book existing = mock(Book.class);

        when(bookRepository.findByIsbn(data.isbn()))
                .thenReturn(Optional.of(existing));
        when(existing.getId()).thenReturn(200L);

        BookImportResult result = service.save(data);

        assertEquals(200L, result.bookId());
        assertFalse(result.created());

        verify(bookRepository).findByIsbn(data.isbn());
        verifyNoMoreInteractions(bookRepository);
        verifyNoInteractions(genreResolver);

        verify(indexTaskService).enqueue(
                SearchDocumentType.BOOK,
                200L
        );
        verify(eventPublisher).publishEvent(
                new SearchIndexTaskRequestedEvent(
                        SearchDocumentType.BOOK,
                        200L
                )
        );
    }

    @Test
    void doesNotRequestIndexWhenSaveFails() {
        BookImportData data = importData();
        Genre genre = mock(Genre.class);

        when(bookRepository.findByIsbn(data.isbn()))
                .thenReturn(Optional.empty());
        when(genreResolver.resolve("8"))
                .thenReturn(genre);
        when(bookRepository.saveAndFlush(any(Book.class)))
                .thenThrow(new IllegalStateException("저장 실패"));

        assertThrows(
                IllegalStateException.class,
                () -> service.save(data)
        );

        verifyNoInteractions(indexTaskService, eventPublisher);
    }

    private BookImportData importData() {
        return new BookImportData(
                "9788937460449",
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
