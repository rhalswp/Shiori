package com.shiori.main.service;

import com.shiori.sentence.dto.response.SentenceResponse;
import com.shiori.sentence.dto.response.SentencesResponse;
import com.shiori.sentence.repository.SentenceRepository;
import com.shiori.sentence.repository.SentenceSummary;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MainSentenceServiceTest {

    @Mock
    private SentenceRepository sentenceRepository;

    @InjectMocks
    private MainSentenceService service;

    @Test
    void returnsSentencesWithAuthorAndBook() {
        SentenceSummary sentence = mock(SentenceSummary.class);

        when(sentence.getId()).thenReturn(1L);
        when(sentence.getContent()).thenReturn("등록된 문장");
        when(sentence.getAuthorId()).thenReturn(42L);
        when(sentence.getAuthorNickname()).thenReturn("reader");
        when(sentence.getBookId()).thenReturn(10L);
        when(sentence.getBookTitle()).thenReturn("테스트 도서");

        when(sentenceRepository.findRandomSentences())
                .thenReturn(List.of(sentence));

        SentencesResponse response = service.getSentences();

        assertThat(response.sentences()).containsExactly(
                new SentenceResponse(
                        1L,
                        "등록된 문장",
                        new SentenceResponse.AuthorResponse(
                                42L,
                                "reader"
                        ),
                        new SentenceResponse.BookResponse(
                                10L,
                                "테스트 도서"
                        )
                )
        );

        verify(sentenceRepository).findRandomSentences();
    }

    @Test
    void returnsEmptyListWhenNoSentencesExist() {
        when(sentenceRepository.findRandomSentences())
                .thenReturn(List.of());

        SentencesResponse response = service.getSentences();

        assertThat(response.sentences()).isEmpty();

        verify(sentenceRepository).findRandomSentences();
    }
}