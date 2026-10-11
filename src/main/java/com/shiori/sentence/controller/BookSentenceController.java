package com.shiori.sentence.controller;

import com.shiori.global.response.ApiResponse;
import com.shiori.sentence.dto.response.SentencesResponse;
import com.shiori.sentence.service.BookSentenceQueryService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/books/{bookId}/sentences")
@RequiredArgsConstructor
public class BookSentenceController {

    private final BookSentenceQueryService sentenceService;

    @GetMapping
    public ResponseEntity<ApiResponse<SentencesResponse>> getSentences(
            @PathVariable Long bookId
    ) {
        SentencesResponse response =
                sentenceService.getSentences(bookId);

        return ResponseEntity.ok(
                ApiResponse.success(response)
        );
    }
}