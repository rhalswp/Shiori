package com.shiori.sentence.controller;

import com.shiori.global.response.ApiResponse;
import com.shiori.sentence.dto.response.SentencesResponse;
import com.shiori.sentence.service.UserSentenceQueryService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/users/{userId}/sentences")
@RequiredArgsConstructor
public class UserSentenceController {

    private final UserSentenceQueryService sentenceService;

    @GetMapping
    public ResponseEntity<ApiResponse<SentencesResponse>> getSentences(
            @PathVariable Long userId
    ) {
        SentencesResponse response =
                sentenceService.getSentences(userId);

        return ResponseEntity.ok(
                ApiResponse.success(response)
        );
    }
}