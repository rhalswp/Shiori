package com.shiori.sentence.service;

import com.shiori.book.repository.BookRepository;
import com.shiori.global.exception.BusinessException;
import com.shiori.global.exception.ErrorCode;
import com.shiori.sentence.dto.response.SentenceResponse;
import com.shiori.sentence.dto.response.SentencesResponse;
import com.shiori.sentence.repository.SentenceRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class BookSentenceQueryService {

    private final BookRepository bookRepository;
    private final SentenceRepository sentenceRepository;

    public SentencesResponse getSentences(Long bookId) {
        validateBook(bookId);

        return new SentencesResponse(
                sentenceRepository.findRandomByBookId(bookId)
                        .stream()
                        .map(SentenceResponse::from)
                        .toList()
        );
    }

    private void validateBook(Long bookId) {
        if (bookId == null || bookId <= 0) {
            throw new BusinessException(
                    ErrorCode.INVALID_INPUT
            );
        }

        if (!bookRepository.existsById(bookId)) {
            throw new BusinessException(
                    ErrorCode.BOOK_NOT_FOUND
            );
        }
    }
}