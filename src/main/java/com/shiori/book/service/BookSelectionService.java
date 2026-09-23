package com.shiori.book.service;

import com.shiori.book.entity.Book;
import com.shiori.book.external.NationalLibraryBook;
import com.shiori.book.external.NationalLibraryClient;
import com.shiori.book.repository.BookRepository;
import com.shiori.genre.entity.Genre;
import com.shiori.genre.repository.GenreRepository;
import com.shiori.global.exception.BusinessException;
import com.shiori.global.exception.ErrorCode;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;

@Service
public class BookSelectionService {

    private static final short UNKNOWN_GENRE = -1;

    private final BookRepository bookRepository;
    private final GenreRepository genreRepository;
    private final NationalLibraryClient libraryClient;

    public BookSelectionService(
            BookRepository bookRepository,
            GenreRepository genreRepository,
            NationalLibraryClient libraryClient
    ) {
        this.bookRepository = bookRepository;
        this.genreRepository = genreRepository;
        this.libraryClient = libraryClient;
    }

    /** 기존 도서 ID 또는 외부 도서 ISBN으로 선택할 도서를 구한다. */
    @Transactional
    public Book resolve(
            Long bookId,
            String isbn
    ) {
        if (bookId != null && isbn != null) {
            throw invalidSelection();
        }

        if (bookId != null) {
            if (bookId <= 0) {
                throw invalidSelection();
            }

            return bookRepository.findById(bookId)
                    .orElseThrow(() ->
                            new BusinessException(
                                    ErrorCode.BOOK_NOT_FOUND
                            )
                    );
        }

        if (isbn == null || isbn.isBlank()) {
            return null;
        }

        String normalizedIsbn =
                normalizeIsbn(isbn);

        return bookRepository
                .findByIsbn(normalizedIsbn)
                .orElseGet(() ->
                        saveExternalBook(normalizedIsbn)
                );
    }

    private Book saveExternalBook(
            String isbn
    ) {
        NationalLibraryBook externalBook =
                findExternalBook(isbn);

        Genre genre = findGenre(
                externalBook.subject()
        );

        bookRepository.insertIfAbsent(
                isbn,
                externalBook.title(),
                externalBook.author(),
                externalBook.publisher(),
                externalBook.thumbnailUrl(),
                genre.getId()
        );

        return bookRepository.findByIsbn(isbn)
                .orElseThrow(() ->
                        new IllegalStateException(
                                "저장한 도서를 찾을 수 없습니다."
                        )
                );
    }

    private NationalLibraryBook findExternalBook(
            String isbn
    ) {
        List<NationalLibraryBook> searched =
                libraryClient.searchByIsbn(isbn);

        return searched.stream()
                .filter(book ->
                        isbn.equals(
                                normalizeExternalIsbn(
                                        book.isbn()
                                )
                        )
                )
                .filter(book ->
                        book.title() != null
                                && !book.title().isBlank()
                )
                .findFirst()
                .orElseThrow(() ->
                        new BusinessException(
                                ErrorCode.BOOK_NOT_FOUND
                        )
                );
    }

    private Genre findGenre(String subject) {
        short genreCode =
                parseGenreCode(subject);

        return genreRepository
                .findByCode(genreCode)
                .or(() ->
                        genreRepository.findByCode(
                                UNKNOWN_GENRE
                        )
                )
                .orElseThrow(() ->
                        new IllegalStateException(
                                "미분류 장르가 필요합니다."
                        )
                );
    }

    private short parseGenreCode(String subject) {
        if (subject == null || subject.isBlank()) {
            return UNKNOWN_GENRE;
        }

        char first = subject.trim().charAt(0);

        if (!Character.isDigit(first)) {
            return UNKNOWN_GENRE;
        }

        return (short) Character.digit(first, 10);
    }

    private String normalizeIsbn(String isbn) {
        String normalized =
                normalizeExternalIsbn(isbn);

        if (normalized.length() != 10
                && normalized.length() != 13) {
            throw new BusinessException(
                    ErrorCode.INVALID_INPUT,
                    Map.of(
                            "isbn",
                            "ISBN은 10자리 또는 13자리여야 합니다."
                    )
            );
        }

        return normalized;
    }

    private String normalizeExternalIsbn(
            String isbn
    ) {
        if (isbn == null) {
            return "";
        }

        return isbn
                .replaceAll("[^0-9Xx]", "")
                .toUpperCase();
    }

    private BusinessException invalidSelection() {
        return new BusinessException(
                ErrorCode.INVALID_INPUT,
                Map.of(
                        "bookId",
                        "도서 ID와 ISBN 중 하나만 선택해 주세요."
                )
        );
    }
}