package com.shiori.ai.service;

import com.shiori.ai.client.GeminiClient;
import com.shiori.ai.dto.response.AiReviewGenerationResponse;
import com.shiori.ai.dto.response.GeminiResponse;
import com.shiori.ai.support.AiReviewResponseParser;
import com.shiori.ai.support.AiReviewResultValidator;
import com.shiori.ai.support.AiReviewPromptBuilder;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.Map;

@Service
@RequiredArgsConstructor
public class AiReviewGenerationService {

    private final AiReviewPromptBuilder aiReviewPromptBuilder;
    private final GeminiClient geminiClient;
    private final AiReviewResponseParser responseParser;
    private final AiReviewResultValidator resultValidator;

    public AiReviewGenerationResponse generate(
            String title,
            String author,
            String isbn,
            String contents,
            Map<Long, String> emotions
    ) {
        String prompt = aiReviewPromptBuilder.build(
                title,
                author,
                isbn,
                contents,
                emotions
        );

        GeminiResponse response = geminiClient.generate(prompt);

        AiReviewGenerationResponse result = responseParser.parse(response);

        resultValidator.validate(
                result,
                emotions.keySet()
        );

        return result;
    }
}
