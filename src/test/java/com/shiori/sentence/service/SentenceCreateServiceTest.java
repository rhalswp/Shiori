package com.shiori.sentence.service;

import com.shiori.book.entity.Book;
import com.shiori.book.repository.BookRepository;
import com.shiori.global.exception.BusinessException;
import com.shiori.global.exception.ErrorCode;
import com.shiori.sentence.dto.request.SentenceCreateRequest;
import com.shiori.sentence.dto.response.SentenceCreateResponse;
import com.shiori.sentence.entity.Sentence;
import com.shiori.sentence.repository.SentenceRepository;
import com.shiori.user.entity.User;
import com.shiori.user.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class SentenceCreateServiceTest {

    private UserRepository userRepository;
    private BookRepository bookRepository;
    private SentenceRepository sentenceRepository;
    private SentenceCreateService service;

    private User user;
    private Book book;

    @BeforeEach
    void setUp() {
        userRepository = mock(UserRepository.class);
        bookRepository = mock(BookRepository.class);
        sentenceRepository =
                mock(SentenceRepository.class);

        service = new SentenceCreateService(
                userRepository,
                bookRepository,
                sentenceRepository
        );

        user = mock(User.class);
        book = mock(Book.class);
    }

    @Test
    void createsSentence() {
        Sentence saved = mock(Sentence.class);

        when(userRepository
                .findByIdAndDeletedAtIsNull(1L))
                .thenReturn(Optional.of(user));
        when(bookRepository.findById(2L))
                .thenReturn(Optional.of(book));
        when(sentenceRepository.save(
                any(Sentence.class)
        )).thenReturn(saved);
        when(saved.getId()).thenReturn(3L);

        SentenceCreateResponse response =
                service.create(
                        1L,
                        new SentenceCreateRequest(
                                "  좋은 문장  ",
                                2L
                        )
                );

        ArgumentCaptor<Sentence> captor =
                ArgumentCaptor.forClass(
                        Sentence.class
                );

        verify(sentenceRepository).save(
                captor.capture()
        );

        Sentence sentence = captor.getValue();

        assertSame(user, sentence.getUser());
        assertSame(book, sentence.getBook());
        assertEquals(
                "좋은 문장",
                sentence.getContent()
        );
        assertEquals(3L, response.id());
    }

    @Test
    void rejectsMissingUser() {
        when(userRepository
                .findByIdAndDeletedAtIsNull(1L))
                .thenReturn(Optional.empty());

        BusinessException exception =
                assertThrows(
                        BusinessException.class,
                        () -> service.create(
                                1L,
                                new SentenceCreateRequest(
                                        "좋은 문장",
                                        2L
                                )
                        )
                );

        assertSame(
                ErrorCode.USER_NOT_FOUND,
                exception.getErrorCode()
        );

        verify(bookRepository, never())
                .findById(any());
        verify(sentenceRepository, never())
                .save(any());
    }

    @Test
    void rejectsMissingBook() {
        when(userRepository
                .findByIdAndDeletedAtIsNull(1L))
                .thenReturn(Optional.of(user));
        when(bookRepository.findById(2L))
                .thenReturn(Optional.empty());

        BusinessException exception =
                assertThrows(
                        BusinessException.class,
                        () -> service.create(
                                1L,
                                new SentenceCreateRequest(
                                        "좋은 문장",
                                        2L
                                )
                        )
                );

        assertSame(
                ErrorCode.BOOK_NOT_FOUND,
                exception.getErrorCode()
        );

        verify(sentenceRepository, never())
                .save(any());
    }
}