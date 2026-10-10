package com.shiori.sentence.service;

import com.shiori.global.exception.BusinessException;
import com.shiori.global.exception.ErrorCode;
import com.shiori.sentence.entity.Sentence;
import com.shiori.sentence.repository.SentenceRepository;
import com.shiori.user.entity.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.OffsetDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class SentenceDeleteServiceTest {

    private static final Long USER_ID = 1L;
    private static final Long OTHER_USER_ID = 2L;
    private static final Long SENTENCE_ID = 10L;

    private SentenceRepository sentenceRepository;
    private Sentence sentence;
    private User author;
    private SentenceDeleteService service;

    @BeforeEach
    void setUp() {
        sentenceRepository =
                mock(SentenceRepository.class);
        sentence = mock(Sentence.class);
        author = mock(User.class);

        service = new SentenceDeleteService(
                sentenceRepository
        );
    }

    @Test
    void deletesSentence() {
        givenSentence(USER_ID);

        service.delete(
                USER_ID,
                SENTENCE_ID
        );

        verify(sentence).delete();
    }

    @Test
    void rejectsMissingSentence() {
        when(sentenceRepository.findForUpdate(SENTENCE_ID))
                .thenReturn(Optional.empty());

        BusinessException exception =
                assertThrows(
                        BusinessException.class,
                        () -> service.delete(
                                USER_ID,
                                SENTENCE_ID
                        )
                );

        assertSame(
                ErrorCode.SENTENCE_NOT_FOUND,
                exception.getErrorCode()
        );

        verify(sentence, never()).delete();
    }

    @Test
    void rejectsDeletedSentence() {
        givenSentence(USER_ID);

        when(sentence.getDeletedAt())
                .thenReturn(OffsetDateTime.now());

        BusinessException exception =
                assertThrows(
                        BusinessException.class,
                        () -> service.delete(
                                USER_ID,
                                SENTENCE_ID
                        )
                );

        assertSame(
                ErrorCode.RESOURCE_DELETED,
                exception.getErrorCode()
        );

        verify(sentence, never()).delete();
    }

    @Test
    void rejectsOtherUser() {
        givenSentence(OTHER_USER_ID);

        BusinessException exception =
                assertThrows(
                        BusinessException.class,
                        () -> service.delete(
                                USER_ID,
                                SENTENCE_ID
                        )
                );

        assertSame(
                ErrorCode.FORBIDDEN,
                exception.getErrorCode()
        );

        verify(sentence, never()).delete();
    }

    private void givenSentence(Long authorId) {
        when(sentenceRepository.findForUpdate(SENTENCE_ID))
                .thenReturn(Optional.of(sentence));
        when(sentence.getUser()).thenReturn(author);
        when(author.getId()).thenReturn(authorId);
    }
}