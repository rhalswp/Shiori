package com.shiori.ai.service;

import com.shiori.ai.client.GeminiClient;
import com.shiori.ai.support.AiRecommendationPromptBuilder;
import com.shiori.ai.support.AiRecommendationResponseParser;
import com.shiori.main.entity.UserRecommendation;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class AiRecommendationGenerationService {

    private final AiRecommendationPromptBuilder promptBuilder;
    private final GeminiClient geminiClient;
    private final AiRecommendationResponseParser responseParser;

    public String generate(
            String bookTitle,
            String bookAuthor,
            List<String> evidence
    ) {
        try {
            String prompt = promptBuilder.build(
                    bookTitle,
                    bookAuthor,
                    evidence
            );

            return responseParser.parse(
                    geminiClient.generate(prompt)
            );
        } catch (RuntimeException exception) {
            // 문구 생성 실패가 추천 도서 제공을 막지 않도록 기본 문구 사용
            log.warn(
                    "AI 추천 문구 생성 실패: type={}",
                    exception.getClass().getSimpleName()
            );

            return UserRecommendation.DEFAULT_REASON;
        }
    }
}