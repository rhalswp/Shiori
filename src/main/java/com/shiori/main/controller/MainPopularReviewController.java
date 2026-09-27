package com.shiori.main.controller;

import com.shiori.global.response.ApiResponse;
import com.shiori.main.dto.response.PopularReviewsResponse;
import com.shiori.main.service.MainPopularReviewService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/main")
@RequiredArgsConstructor
public class MainPopularReviewController {

    private final MainPopularReviewService popularReviewService;

    @GetMapping("/popular-reviews")
    public ResponseEntity<ApiResponse<PopularReviewsResponse>> getPopularReviews() {
        return ResponseEntity.ok(
                ApiResponse.success(popularReviewService.getPopularReviewsResponse())
        );
    }
}