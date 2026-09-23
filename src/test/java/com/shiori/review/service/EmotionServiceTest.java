package com.shiori.review.service;

import com.shiori.emotion.entity.Emotion;
import com.shiori.emotion.repository.EmotionRepository;
import com.shiori.global.exception.BusinessException;
import com.shiori.global.exception.ErrorCode;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class EmotionServiceTest {

    @Mock
    private EmotionRepository emotionRepository;

    private EmotionService emotionService;

    @BeforeEach
    void setUp() {
        emotionService = new EmotionService(
                emotionRepository
        );
    }

    @Test
    void resolvesMultipleEmotions() {
        Emotion first = emotion(1L);
        Emotion second = emotion(2L);

        when(emotionRepository.findAllById(
                Set.of(1L, 2L)
        )).thenReturn(
                List.of(first, second)
        );

        Set<Emotion> result = emotionService.resolve(
                List.of(2L, 1L, 2L)
        );

        assertEquals(2, result.size());

        assertEquals(
                List.of(2L, 1L),
                result.stream()
                        .map(Emotion::getId)
                        .toList()
        );

        verify(emotionRepository)
                .findAllById(
                        Set.of(1L, 2L)
                );
    }

    @Test
    void returnsEmptyForNoIds() {
        Set<Emotion> result =
                emotionService.resolve(List.of());

        assertEquals(Set.of(), result);

        verify(
                emotionRepository,
                never()
        ).findAllById(
                org.mockito.ArgumentMatchers.anySet()
        );
    }

    @Test
    void rejectsUnknownEmotion() {
        Emotion first = emotion(1L);

        when(emotionRepository.findAllById(
                Set.of(1L, 999L)
        )).thenReturn(List.of(first));

        BusinessException exception =
                assertThrows(
                        BusinessException.class,
                        () -> emotionService.resolve(
                                List.of(1L, 999L)
                        )
                );

        assertEquals(
                ErrorCode.INVALID_INPUT,
                exception.getErrorCode()
        );

        assertEquals(
                "존재하지 않는 감정이 포함되어 있습니다.",
                exception.getFields().get("emotionIds")
        );
    }

    private Emotion emotion(Long id) {
        Emotion emotion = mock(Emotion.class);

        when(emotion.getId())
                .thenReturn(id);

        return emotion;
    }
}