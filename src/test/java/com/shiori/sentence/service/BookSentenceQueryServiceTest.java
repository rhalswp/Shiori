package com.shiori.sentence.service;

import com.shiori.book.repository.BookRepository;
import com.shiori.global.exception.BusinessException;
import com.shiori.global.exception.ErrorCode;
import com.shiori.sentence.dto.response.SentenceResponse;
import com.shiori.sentence.dto.response.SentencesResponse;
import com.shiori.sentence.repository.SentenceRepository;
import com.shiori.sentence.repository.SentenceSummary;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class BookSentenceQueryServiceTest {

    private BookRepository bookRepository;
    private SentenceRepository sentenceRepository;
    private BookSentenceQueryService service;

    @BeforeEach
    void setUp() {
        bookRepository = mock(BookRepository.class);
        sentenceRepository =
                mock(SentenceRepository.class);

        service = new BookSentenceQueryService(
                bookRepository,
                sentenceRepository
        );
    }

    @Test
    void returnsSentences() {
        SentenceSummary sentence =
                mock(SentenceSummary.class);

        when(bookRepository.existsById(10L))
                .thenReturn(true);
        when(sentence.getId()).thenReturn(1L);
        when(sentence.getContent())
                .thenReturn("기억하고 싶은 문장");
        when(sentence.getAuthorId()).thenReturn(20L);
        when(sentence.getAuthorNickname())
                .thenReturn("reader");
        when(sentence.getBookId()).thenReturn(10L);
        when(sentence.getBookTitle())
                .thenReturn("데미안");
        when(sentenceRepository.findRandomByBookId(10L))
                .thenReturn(List.of(sentence));

        SentencesResponse result =
                service.getSentences(10L);

        assertEquals(
                List.of(new SentenceResponse(
                        1L,
                        "기억하고 싶은 문장",
                        new SentenceResponse.AuthorResponse(
                                20L,
                                "reader"
                        ),
                        new SentenceResponse.BookResponse(
                                10L,
                                "데미안"
                        )
                )),
                result.sentences()
        );

        verify(sentenceRepository)
                .findRandomByBookId(10L);
    }

    @Test
    void returnsEmptyList() {
        when(bookRepository.existsById(10L))
                .thenReturn(true);
        when(sentenceRepository.findRandomByBookId(10L))
                .thenReturn(List.of());

        SentencesResponse result =
                service.getSentences(10L);

        assertEquals(
                List.of(),
                result.sentences()
        );
    }

    @Test
    void rejectsMissingBook() {
        when(bookRepository.existsById(10L))
                .thenReturn(false);

        BusinessException exception =
                assertThrows(
                        BusinessException.class,
                        () -> service.getSentences(10L)
                );

        assertSame(
                ErrorCode.BOOK_NOT_FOUND,
                exception.getErrorCode()
        );

        verify(sentenceRepository, never())
                .findRandomByBookId(10L);
    }

    @Test
    void rejectsInvalidId() {
        BusinessException exception =
                assertThrows(
                        BusinessException.class,
                        () -> service.getSentences(0L)
                );

        assertSame(
                ErrorCode.INVALID_INPUT,
                exception.getErrorCode()
        );

        verify(bookRepository, never())
                .existsById(0L);
        verify(sentenceRepository, never())
                .findRandomByBookId(0L);
    }
}