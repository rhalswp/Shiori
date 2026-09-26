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

    /** 내부 DB에 저장된 도서를 선택한다. */
    @Transactional(readOnly = true)
    public Book resolve(Long bookId) {
        validateBookId(bookId);

        if (bookId == null) {
            return null;
        }

        return bookRepository.findById(bookId)
                .orElseThrow(this::bookNotFound);
    }

    /** 리뷰 발행 통계 계산이 끝날 때까지 도서 행을 잠근다. */
    @Transactional
    public Book resolveForUpdate(Long bookId) {
        validateBookId(bookId);

        if (bookId == null) {
            return null;
        }

        return bookRepository.findForUpdate(bookId)
                .orElseThrow(this::bookNotFound);
    }

    private void validateBookId(Long bookId) {
        if (bookId != null && bookId <= 0) {
            throw new BusinessException(
                    ErrorCode.INVALID_INPUT,
                    Map.of(
                            "bookId",
                            "올바른 도서 ID를 입력해 주세요."
                    )
            );
        }
    }

    private BusinessException bookNotFound() {
        return new BusinessException(
                ErrorCode.BOOK_NOT_FOUND
        );
    }
}