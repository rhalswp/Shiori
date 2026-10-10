package com.shiori.sentence.service;

import com.shiori.global.exception.BusinessException;
import com.shiori.global.exception.ErrorCode;
import com.shiori.sentence.dto.response.SentenceResponse;
import com.shiori.sentence.dto.response.SentencesResponse;
import com.shiori.sentence.repository.SentenceRepository;
import com.shiori.sentence.repository.SentenceSummary;
import com.shiori.user.entity.User;
import com.shiori.user.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class UserSentenceQueryServiceTest {

    private UserRepository userRepository;
    private SentenceRepository sentenceRepository;
    private UserSentenceQueryService service;

    @BeforeEach
    void setUp() {
        userRepository = mock(UserRepository.class);
        sentenceRepository =
                mock(SentenceRepository.class);

        service = new UserSentenceQueryService(
                userRepository,
                sentenceRepository
        );
    }

    @Test
    void returnsSentences() {
        User user = mock(User.class);
        SentenceSummary sentence =
                mock(SentenceSummary.class);

        when(userRepository
                .findByIdAndDeletedAtIsNull(10L))
                .thenReturn(Optional.of(user));

        when(sentence.getId()).thenReturn(30L);
        when(sentence.getContent())
                .thenReturn("기억하고 싶은 문장");
        when(sentence.getAuthorId())
                .thenReturn(10L);
        when(sentence.getAuthorNickname())
                .thenReturn("shiori");
        when(sentence.getBookId())
                .thenReturn(20L);
        when(sentence.getBookTitle())
                .thenReturn("데미안");

        when(sentenceRepository.findByUserId(10L))
                .thenReturn(List.of(sentence));

        SentencesResponse result =
                service.getSentences(10L);

        assertEquals(
                List.of(
                        new SentenceResponse(
                                30L,
                                "기억하고 싶은 문장",
                                new SentenceResponse.AuthorResponse(
                                        10L,
                                        "shiori"
                                ),
                                new SentenceResponse.BookResponse(
                                        20L,
                                        "데미안"
                                )
                        )
                ),
                result.sentences()
        );
    }

    @Test
    void returnsEmptyList() {
        User user = mock(User.class);

        when(userRepository
                .findByIdAndDeletedAtIsNull(10L))
                .thenReturn(Optional.of(user));
        when(sentenceRepository.findByUserId(10L))
                .thenReturn(List.of());

        SentencesResponse result =
                service.getSentences(10L);

        assertEquals(
                List.of(),
                result.sentences()
        );
    }

    @Test
    void rejectsMissingUser() {
        when(userRepository
                .findByIdAndDeletedAtIsNull(10L))
                .thenReturn(Optional.empty());

        BusinessException exception =
                assertThrows(
                        BusinessException.class,
                        () -> service.getSentences(10L)
                );

        assertSame(
                ErrorCode.USER_NOT_FOUND,
                exception.getErrorCode()
        );

        verify(sentenceRepository, never())
                .findByUserId(10L);
    }
}