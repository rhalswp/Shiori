package com.shiori.review.controller;

import com.shiori.global.response.ApiResponse;
import com.shiori.review.dto.request.ReviewExploreRequest;
import com.shiori.review.dto.response.ReviewExploreResponse;
import com.shiori.review.service.ReviewExploreService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/reviews")
@RequiredArgsConstructor
public class ReviewExploreController {

    private final ReviewExploreService exploreService;

    @GetMapping
    public ResponseEntity<ApiResponse<ReviewExploreResponse>> getReviews(
            @Valid @ModelAttribute ReviewExploreRequest request,
            @AuthenticationPrincipal Jwt jwt
    ) {
        Long viewerId = jwt == null
                ? null
                : Long.valueOf(jwt.getSubject());

        ReviewExploreResponse response =
                exploreService.getReviews(request, viewerId);

        return ResponseEntity.ok(ApiResponse.success(response));
    }
}