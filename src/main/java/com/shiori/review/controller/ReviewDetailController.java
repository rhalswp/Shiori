package com.shiori.review.controller;

import com.shiori.global.response.ApiResponse;
import com.shiori.review.dto.response.ReviewDetail;
import com.shiori.review.service.ReviewDetailService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/reviews")
@RequiredArgsConstructor
public class ReviewDetailController {

    private final ReviewDetailService reviewDetailService;

    /** 발행 글은 누구나, 임시 글은 작성자만 조회한다. */
    @GetMapping("/{reviewId}")
    public ResponseEntity<ApiResponse<ReviewDetail>> getDetail(
            @PathVariable Long reviewId,
            @AuthenticationPrincipal Jwt jwt
    ) {
        Long viewerId = jwt == null ? null : Long.valueOf(jwt.getSubject());
        return ResponseEntity.ok(
                ApiResponse.success(reviewDetailService.getDetail(reviewId, viewerId))
        );
    }
}
