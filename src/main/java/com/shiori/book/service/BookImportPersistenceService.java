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
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

@Service
public class BookImportPersistenceService {

    private final BookRepository bookRepository;
    private final BookImportGenreResolver genreResolver;
    private final SearchIndexTaskEnqueueService indexTaskService;
    private final ApplicationEventPublisher eventPublisher;

    public BookImportPersistenceService(
            BookRepository bookRepository,
            BookImportGenreResolver genreResolver,
            SearchIndexTaskEnqueueService indexTaskService,
            ApplicationEventPublisher eventPublisher
    ) {
        this.bookRepository = bookRepository;
        this.genreResolver = genreResolver;
        this.indexTaskService = indexTaskService;
        this.eventPublisher = eventPublisher;
    }

    @Transactional
    public Optional<BookImportResult> findExisting(String isbn) {
        return bookRepository.findByIsbn(isbn).map(existing -> {
            requestIndex(existing.getId());
            return new BookImportResult(existing.getId(), false);
        });
    }

    @Transactional
    public BookImportResult save(BookImportData data) {
        Book existing = bookRepository.findByIsbn(data.isbn())
                .orElse(null);

        if (existing != null) {
            requestIndex(existing.getId());

            return new BookImportResult(existing.getId(), false);
        }

        Genre genre = genreResolver.resolve(data.subject());

        Book book = Book.create(
                data.isbn(),
                data.title(),
                data.author(),
                data.publisher(),
                data.thumbnailUrl(),
                data.contents(),
                data.publishedAt(),
                genre,
                data.toc()
        );

        Book saved = bookRepository.saveAndFlush(book);

        requestIndex(saved.getId());

        return new BookImportResult(saved.getId(), true);
    }

    private void requestIndex(Long bookId) {
        indexTaskService.enqueue(SearchDocumentType.BOOK, bookId);

        eventPublisher.publishEvent(
                new SearchIndexTaskRequestedEvent(
                        SearchDocumentType.BOOK,
                        bookId
                )
        );
    }
}
