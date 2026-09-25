package com.shiori.review.controller;

import com.shiori.global.response.ApiResponse;
import com.shiori.review.service.ReviewDeleteService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/reviews")
public class ReviewDeleteController {

    private final ReviewDeleteService deleteService;

    public ReviewDeleteController(
            ReviewDeleteService deleteService
    ) {
        this.deleteService = deleteService;
    }

    /** 작성자 본인의 리뷰를 삭제한다. */
    @DeleteMapping("/{reviewId}")
    public ResponseEntity<ApiResponse<Void>> deleteReview(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable Long reviewId
    ) {
        Long userId = Long.valueOf(
                jwt.getSubject()
        );

        deleteService.delete(
                userId,
                reviewId
        );

        return ResponseEntity.ok(
                ApiResponse.success(null)
        );
    }
}