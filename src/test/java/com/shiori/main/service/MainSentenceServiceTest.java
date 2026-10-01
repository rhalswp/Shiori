package com.shiori.main.service;

import com.shiori.book.entity.Book;
import com.shiori.sentence.dto.response.SentenceResponse;
import com.shiori.sentence.dto.response.SentencesResponse;
import com.shiori.sentence.entity.Sentence;
import com.shiori.sentence.repository.SentenceRepository;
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
    void returnsSentences() {
        Sentence first = mockSentence(1L, 10L, "첫 번째 문장");
        Sentence second = mockSentence(2L, 20L, "두 번째 문장");

        when(sentenceRepository.findRandomSentences())
                .thenReturn(List.of(first, second));

        SentencesResponse response = service.getSentences();

        assertThat(response.sentences()).containsExactly(
                new SentenceResponse(1L, 10L, "첫 번째 문장"),
                new SentenceResponse(2L, 20L, "두 번째 문장")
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

    private Sentence mockSentence(Long id, Long bookId, String content) {
        Sentence sentence = mock(Sentence.class);
        Book book = mock(Book.class);

        when(sentence.getId()).thenReturn(id);
        when(sentence.getBook()).thenReturn(book);
        when(book.getId()).thenReturn(bookId);
        when(sentence.getContent()).thenReturn(content);

        return sentence;
    }
}