package com.shiori.book.service;

import com.shiori.book.dto.response.ExternalBookResponse;
import com.shiori.book.dto.response.ExternalBookSearchResponse;
import com.shiori.book.entity.Book;
import com.shiori.book.external.NationalLibraryBook;
import com.shiori.book.external.NationalLibraryClient;
import com.shiori.book.repository.BookRepository;
import com.shiori.global.exception.BusinessException;
import com.shiori.global.exception.ErrorCode;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class BookSearchService {

    private final NationalLibraryClient libraryClient;
    private final BookRepository bookRepository;

    @Transactional(readOnly = true)
    public ExternalBookSearchResponse searchExternal(
            String keyword
    ) {
        if (keyword == null || keyword.isBlank()) {
            throw new BusinessException(
                    ErrorCode.INVALID_INPUT,
                    Map.of(
                            "keyword",
                            "검색어를 입력해 주세요."
                    )
            );
        }

        List<NationalLibraryBook> searched =
                libraryClient.searchByTitle(
                        keyword.trim()
                );

        LinkedHashMap<String, NationalLibraryBook> byIsbn =
                new LinkedHashMap<>();

        for (NationalLibraryBook book : searched) {
            if (book.isbn() == null
                    || book.isbn().isBlank()
                    || book.title() == null
                    || book.title().isBlank()) {
                continue;
            }

            String isbn = book.isbn()
                    .replaceAll("[^0-9Xx]", "")
                    .toUpperCase();

            if (isbn.length() != 10
                    && isbn.length() != 13) {
                continue;
            }

            byIsbn.putIfAbsent(isbn, book);
        }

        if (byIsbn.isEmpty()) {
            return new ExternalBookSearchResponse(
                    List.of()
            );
        }

        Map<String, Long> existingIds =
                bookRepository
                        .findAllByIsbnIn(
                                byIsbn.keySet()
                        )
                        .stream()
                        .collect(
                                Collectors.toMap(
                                        Book::getIsbn,
                                        Book::getId
                                )
                        );

        List<ExternalBookResponse> items =
                byIsbn.entrySet()
                        .stream()
                        .map(entry -> {
                            NationalLibraryBook book =
                                    entry.getValue();

                            return new ExternalBookResponse(
                                    entry.getKey(),
                                    book.title(),
                                    book.author(),
                                    book.publisher(),
                                    book.thumbnailUrl(),
                                    existingIds.get(
                                            entry.getKey()
                                    )
                            );
                        })
                        .toList();

        return new ExternalBookSearchResponse(items);
    }
}