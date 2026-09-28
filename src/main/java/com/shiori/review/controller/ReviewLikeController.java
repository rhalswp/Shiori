package com.shiori.review.controller;

import com.shiori.global.response.ApiResponse;
import com.shiori.review.dto.response.ReviewLikeResponse;
import com.shiori.review.service.ReviewLikeService;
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
        "/api/v1/reviews/{reviewId}/like"
)
public class ReviewLikeController {

    private final ReviewLikeService likeService;

    public ReviewLikeController(
            ReviewLikeService likeService
    ) {
        this.likeService = likeService;
    }

    @PostMapping
    public ResponseEntity<ApiResponse<ReviewLikeResponse>>
    save(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable Long reviewId
    ) {
        Long userId = Long.valueOf(jwt.getSubject());

        ReviewLikeResponse response =
                likeService.save(userId, reviewId);

        return ResponseEntity.ok(
                ApiResponse.success(response)
        );
    }

    @DeleteMapping
    public ResponseEntity<ApiResponse<ReviewLikeResponse>>
    remove(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable Long reviewId
    ) {
        Long userId = Long.valueOf(jwt.getSubject());

        ReviewLikeResponse response =
                likeService.remove(userId, reviewId);

        return ResponseEntity.ok(
                ApiResponse.success(response)
        );
    }
}