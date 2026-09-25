package com.shiori.book.service;

import com.shiori.book.entity.Book;
import com.shiori.book.repository.BookRepository;
import com.shiori.global.exception.BusinessException;
import com.shiori.global.exception.ErrorCode;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;

@Service
public class BookSelectionService {

    private final BookRepository bookRepository;

    public BookSelectionService(
            BookRepository bookRepository
    ) {
        this.bookRepository = bookRepository;
    }

    /**
     * 내부 DB에 저장된 도서를 선택한다.
     * 도서를 선택하지 않은 경우 null을 반환한다.
     */
    @Transactional(readOnly = true)
    public Book resolve(
            Long bookId,
            String isbn
    ) {
        if (isbn != null && !isbn.isBlank()) {
            throw new BusinessException(
                    ErrorCode.INVALID_INPUT,
                    Map.of(
                            "isbn",
                            "리뷰에서는 저장된 도서 ID를 선택해 주세요."
                    )
            );
        }

        if (bookId == null) {
            return null;
        }

        if (bookId <= 0) {
            throw new BusinessException(
                    ErrorCode.INVALID_INPUT,
                    Map.of(
                            "bookId",
                            "올바른 도서 ID를 입력해 주세요."
                    )
            );
        }

        return bookRepository.findById(bookId)
                .orElseThrow(
                        () -> new BusinessException(
                                ErrorCode.BOOK_NOT_FOUND
                        )
                );
    }
}