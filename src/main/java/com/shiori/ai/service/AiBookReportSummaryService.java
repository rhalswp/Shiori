package com.shiori.ai.service;

import com.shiori.ai.client.GeminiClient;
import com.shiori.ai.support.AiBookReportPromptBuilder;
import com.shiori.ai.support.AiReportSummaryParser;
import com.shiori.book.dto.response.BookReportResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class AiBookReportSummaryService {

    private final GeminiClient geminiClient;
    private final AiBookReportPromptBuilder promptBuilder;
    private final AiReportSummaryParser responseParser;

    public String generate(BookReportResponse report) {
        return responseParser.parse(geminiClient.generate(promptBuilder.build(report)));
    }
}
