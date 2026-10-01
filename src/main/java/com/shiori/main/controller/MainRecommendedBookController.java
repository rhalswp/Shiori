package com.shiori.main.controller;

import com.shiori.global.response.ApiResponse;
import com.shiori.main.dto.response.RecommendedBooksResponse;
import com.shiori.main.service.MainRecommendedBookService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/main")
@RequiredArgsConstructor
public class MainRecommendedBookController {

    private final MainRecommendedBookService recommendedBookService;

    @GetMapping("/recommended-books")
    public ResponseEntity<ApiResponse<RecommendedBooksResponse>> getRecommendedBooks() {
        RecommendedBooksResponse response =
                recommendedBookService.getTodayBooks();

        return ResponseEntity.ok(ApiResponse.success(response));
    }
}