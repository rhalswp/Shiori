package com.shiori.review.controller;

import com.shiori.global.response.ApiResponse;
import com.shiori.review.dto.response.ReviewBookmarkResponse;
import com.shiori.review.service.ReviewBookmarkService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping(
        "/api/v1/reviews/{reviewId}/bookmark"
)
public class ReviewBookmarkController {

    private final ReviewBookmarkService bookmarkService;

    public ReviewBookmarkController(
            ReviewBookmarkService bookmarkService
    ) {
        this.bookmarkService = bookmarkService;
    }

    @PostMapping
    public ResponseEntity<ApiResponse<ReviewBookmarkResponse>>
    save(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable Long reviewId
    ) {
        Long userId = Long.valueOf(jwt.getSubject());

        ReviewBookmarkResponse response =
                bookmarkService.save(userId, reviewId);

        return ResponseEntity.ok(
                ApiResponse.success(response)
        );
    }

    @DeleteMapping
    public ResponseEntity<ApiResponse<ReviewBookmarkResponse>>
    remove(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable Long reviewId
    ) {
        Long userId = Long.valueOf(jwt.getSubject());

        ReviewBookmarkResponse response =
                bookmarkService.remove(userId, reviewId);

        return ResponseEntity.ok(
                ApiResponse.success(response)
        );
    }
}