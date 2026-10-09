package com.shiori.ai.service;

import com.shiori.ai.client.GeminiClient;
import com.shiori.ai.dto.response.GeminiResponse;
import com.shiori.ai.support.AiRecommendationPromptBuilder;
import com.shiori.ai.support.AiRecommendationResponseParser;
import com.shiori.main.entity.UserRecommendation;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AiRecommendationGenerationServiceTest {

    private static final String TITLE = "데미안";
    private static final String AUTHOR = "헤르만 헤세";
    private static final String PROMPT = "추천 문구 생성 프롬프트";
    private static final List<String> EVIDENCE =
            List.of("사용자가 선호하는 문학 장르에 해당함");

    @Mock
    private AiRecommendationPromptBuilder promptBuilder;

    @Mock
    private GeminiClient geminiClient;

    @Mock
    private AiRecommendationResponseParser responseParser;

    @Mock
    private GeminiResponse response;

    private AiRecommendationGenerationService service;

    @BeforeEach
    void setUp() {
        service = new AiRecommendationGenerationService(
                promptBuilder,
                geminiClient,
                responseParser
        );
    }

    @Test
    void returnsGeneratedReason() {
        stubPrompt();
        when(geminiClient.generate(PROMPT)).thenReturn(response);
        when(responseParser.parse(response))
                .thenReturn("선호하시는 문학 장르의 도서예요.");

        String result = service.generate(TITLE, AUTHOR, EVIDENCE);

        assertThat(result)
                .isEqualTo("선호하시는 문학 장르의 도서예요.");

        var order = inOrder(
                promptBuilder,
                geminiClient,
                responseParser
        );
        order.verify(promptBuilder).build(TITLE, AUTHOR, EVIDENCE);
        order.verify(geminiClient).generate(PROMPT);
        order.verify(responseParser).parse(response);
        verifyNoMoreInteractions(
                promptBuilder,
                geminiClient,
                responseParser
        );
    }

    @Test
    void returnsDefaultReasonWhenPromptBuildFails() {
        when(promptBuilder.build(TITLE, AUTHOR, EVIDENCE))
                .thenThrow(new IllegalArgumentException(
                        "선정 근거가 없습니다."
                ));

        assertThat(service.generate(TITLE, AUTHOR, EVIDENCE))
                .isEqualTo(UserRecommendation.DEFAULT_REASON);

        verifyNoInteractions(geminiClient, responseParser);
    }

    @Test
    void returnsDefaultReasonWithoutRetryWhenApiCallFails() {
        stubPrompt();
        when(geminiClient.generate(PROMPT))
                .thenThrow(new IllegalStateException(
                        "Gemini 호출에 실패했습니다."
                ));

        assertThat(service.generate(TITLE, AUTHOR, EVIDENCE))
                .isEqualTo(UserRecommendation.DEFAULT_REASON);

        verify(geminiClient, times(1)).generate(PROMPT);
        verifyNoMoreInteractions(geminiClient);
        verifyNoInteractions(responseParser);
    }

    @Test
    void returnsDefaultReasonWhenResponseIsInvalid() {
        stubPrompt();
        when(geminiClient.generate(PROMPT)).thenReturn(response);
        when(responseParser.parse(response))
                .thenThrow(new IllegalStateException(
                        "추천 문구 응답이 유효하지 않습니다."
                ));

        assertThat(service.generate(TITLE, AUTHOR, EVIDENCE))
                .isEqualTo(UserRecommendation.DEFAULT_REASON);

        verify(geminiClient, times(1)).generate(PROMPT);
        verify(responseParser).parse(response);
        verifyNoMoreInteractions(geminiClient, responseParser);
    }

    private void stubPrompt() {
        when(promptBuilder.build(TITLE, AUTHOR, EVIDENCE))
                .thenReturn(PROMPT);
    }
}