package com.shiori.ai.service;

import com.shiori.ai.client.GeminiClient;
import com.shiori.ai.dto.response.AiReviewGenerationResponse;
import com.shiori.ai.dto.response.GeminiResponse;
import com.shiori.ai.support.AiReviewResponseParser;
import com.shiori.ai.support.AiReviewPromptBuilder;
import com.shiori.ai.support.AiReviewResultValidator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AiReviewGenerationServiceTest {

    private static final Map<Long, String> EMOTIONS =
            Map.of(1L, "위로");

    @Mock
    private AiReviewPromptBuilder aiReviewPromptBuilder;

    @Mock
    private GeminiClient geminiClient;

    @Mock
    private AiReviewResponseParser responseParser;

    @Mock
    private AiReviewResultValidator resultValidator;

    private AiReviewGenerationService service;

    @BeforeEach
    void setUp() {
        service = new AiReviewGenerationService(
                aiReviewPromptBuilder,
                geminiClient,
                responseParser,
                resultValidator
        );
    }

    @Test
    void returnsValidatedSuccessResult() {
        AiReviewGenerationResponse result = new AiReviewGenerationResponse(
                AiReviewGenerationResponse.Status.SUCCESS,
                "제목",
                "본문",
                (short) 8,
                List.of(1L),
                List.of()
        );

        stubGeneration(result);

        assertThat(generate()).isSameAs(result);

        var order = inOrder(
                aiReviewPromptBuilder,
                geminiClient,
                responseParser,
                resultValidator
        );

        order.verify(aiReviewPromptBuilder).build(
                "도서 제목",
                "저자",
                "9788937460449",
                "책소개",
                EMOTIONS
        );
        order.verify(geminiClient).generate("프롬프트");
        order.verify(responseParser).parse(
                new GeminiResponse(List.of(), null)
        );
        order.verify(resultValidator).validate(
                result,
                EMOTIONS.keySet()
        );
    }

    @Test
    void returnsValidatedFailedResult() {
        AiReviewGenerationResponse result = new AiReviewGenerationResponse(
                AiReviewGenerationResponse.Status.FAILED,
                null,
                null,
                null,
                List.of(),
                List.of()
        );

        stubGeneration(result);

        assertThat(generate()).isSameAs(result);

        verify(resultValidator).validate(
                result,
                EMOTIONS.keySet()
        );
    }

    @Test
    void stopsWhenApiCallFails() {
        stubPrompt();

        when(geminiClient.generate("프롬프트"))
                .thenThrow(new IllegalStateException(
                        "API 호출 실패"
                ));

        assertThrows(IllegalStateException.class,
                this::generate);

        verifyNoInteractions(
                responseParser,
                resultValidator
        );
    }

    @Test
    void propagatesValidationFailure() {
        AiReviewGenerationResponse result = new AiReviewGenerationResponse(
                AiReviewGenerationResponse.Status.SUCCESS,
                null,
                null,
                null,
                List.of(),
                List.of()
        );

        stubGeneration(result);

        doThrow(new IllegalStateException("잘못된 결과"))
                .when(resultValidator)
                .validate(result, EMOTIONS.keySet());

        assertThrows(IllegalStateException.class,
                this::generate);
    }

    private void stubPrompt() {
        when(aiReviewPromptBuilder.build(
                "도서 제목",
                "저자",
                "9788937460449",
                "책소개",
                EMOTIONS
        )).thenReturn("프롬프트");
    }

    private void stubGeneration(AiReviewGenerationResponse result) {
        stubPrompt();

        GeminiResponse response =
                new GeminiResponse(List.of(), null);

        when(geminiClient.generate("프롬프트"))
                .thenReturn(response);

        when(responseParser.parse(response))
                .thenReturn(result);
    }

    private AiReviewGenerationResponse generate() {
        return service.generate(
                "도서 제목",
                "저자",
                "9788937460449",
                "책소개",
                EMOTIONS
        );
    }
}
