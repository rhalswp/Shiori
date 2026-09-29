package com.shiori.review.controller;

import com.shiori.global.response.ApiResponse;
import com.shiori.review.dto.response.UserReviewListResponse;
import com.shiori.review.service.UserReviewQueryService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/users/{userId}/reviews")
@RequiredArgsConstructor
public class UserReviewController {

    private final UserReviewQueryService queryService;

    @GetMapping
    public ResponseEntity<ApiResponse<UserReviewListResponse>>
    getReviews(
            @PathVariable Long userId,
            @AuthenticationPrincipal Jwt jwt,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "4") int size
    ) {
        Long viewerId = jwt == null
                ? null
                : Long.valueOf(jwt.getSubject());

        UserReviewListResponse response =
                queryService.getReviews(
                        userId,
                        viewerId,
                        page,
                        size
                );

        return ResponseEntity.ok(
                ApiResponse.success(response)
        );
    }
}