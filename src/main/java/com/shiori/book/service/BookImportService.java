package com.shiori.book.service;

import com.shiori.book.client.LibraryNaruClient;
import com.shiori.book.dto.BookImportData;
import com.shiori.book.dto.BookImportResult;
import com.shiori.book.dto.LibraryNaruBook;
import com.shiori.book.support.IsbnNormalizer;
import com.shiori.book.support.LibraryNaruBookMapper;
import org.hibernate.exception.ConstraintViolationException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
public class BookImportService {

    private final LibraryNaruClient client;

    private final LibraryNaruBookMapper mapper;

    private final BookImportPersistenceService persistenceService;

    public BookImportService(
            LibraryNaruClient client,
            LibraryNaruBookMapper mapper,
            BookImportPersistenceService persistenceService
    ) {
        this.client = client;
        this.mapper = mapper;
        this.persistenceService = persistenceService;
    }

    @Transactional(propagation = Propagation.NEVER)
    public BookImportResult importBook(String value) {
        String isbn = IsbnNormalizer.normalize(value);

        BookImportResult existing = persistenceService.findExisting(isbn).orElse(null);
        if (existing != null) {
            return existing;
        }

        LibraryNaruBook source = client.findByIsbn(isbn)
                .orElseThrow(() -> new IllegalArgumentException(
                        "해당 ISBN의 도서를 찾을 수 없습니다."
                ));

        BookImportData data = mapper.map(isbn, source);

        try {
            return persistenceService.save(data);
        } catch (DataIntegrityViolationException exception) {
            if (!isIsbnDuplicate(exception)) {
                throw exception;
            }

            return persistenceService.save(data);
        }
    }

    private boolean isIsbnDuplicate(Throwable exception) {
        Throwable current = exception;

        while (current != null) {
            if (current instanceof ConstraintViolationException violation) {
                return "23505".equals(violation.getSQLState())
                        && "ux_books_isbn".equals(
                        violation.getConstraintName()
                );
            }

            current = current.getCause();
        }

        return false;
    }
}
