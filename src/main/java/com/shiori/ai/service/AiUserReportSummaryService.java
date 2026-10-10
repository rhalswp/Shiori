package com.shiori.ai.service;

import com.shiori.ai.client.GeminiClient;
import com.shiori.ai.support.AiUserReportPromptBuilder;
import com.shiori.ai.support.AiReportSummaryParser;
import com.shiori.user.dto.response.UserReportResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class AiUserReportSummaryService {

    private final GeminiClient geminiClient;
    private final AiUserReportPromptBuilder promptBuilder;
    private final AiReportSummaryParser responseParser;

    public String generate(UserReportResponse report) {
        return responseParser.parse(geminiClient.generate(promptBuilder.build(report)));
    }
}
