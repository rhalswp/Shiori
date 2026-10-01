package com.shiori.main.controller;

import com.shiori.global.response.ApiResponse;
import com.shiori.main.service.MainSentenceService;
import com.shiori.sentence.dto.response.SentencesResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/main")
@RequiredArgsConstructor
public class MainSentenceController {

    private final MainSentenceService sentenceService;

    @GetMapping("/sentences")
    public ResponseEntity<ApiResponse<SentencesResponse>> getSentences() {
        SentencesResponse response =
                sentenceService.getSentences();

        return ResponseEntity.ok(ApiResponse.success(response));
    }
}