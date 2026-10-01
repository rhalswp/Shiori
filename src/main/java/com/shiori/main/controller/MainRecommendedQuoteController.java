package com.shiori.main.controller;

import com.shiori.global.response.ApiResponse;
import com.shiori.main.service.MainRecommendedQuoteService;
import com.shiori.quote.dto.response.QuotesResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/main")
@RequiredArgsConstructor
public class MainRecommendedQuoteController {

    private final MainRecommendedQuoteService recommendedQuoteService;

    @GetMapping("/recommended-quotes")
    public ResponseEntity<ApiResponse<QuotesResponse>> getRecommendedQuotes() {
        QuotesResponse response =
                recommendedQuoteService.getRecommendedQuotes();

        return ResponseEntity.ok(ApiResponse.success(response));
    }
}