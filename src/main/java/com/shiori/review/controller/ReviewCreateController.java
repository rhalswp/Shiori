package com.shiori.review.controller;

import com.shiori.global.response.ApiResponse;
import com.shiori.review.dto.request.ReviewCreateRequest;
import com.shiori.review.dto.response.ReviewCreateResponse;
import com.shiori.review.entity.ReviewStatus;
import com.shiori.review.service.ReviewDraftCommandService;
import com.shiori.review.service.ReviewPublishService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/reviews")
@RequiredArgsConstructor
public class ReviewCreateController {

    private final ReviewDraftCommandService reviewDraftCommandService;
    private final ReviewPublishService reviewPublishService;

    /** 요청 상태에 따라 임시저장하거나 바로 발행하고 새 글 번호를 반환한다. */
    @PostMapping
    public ResponseEntity<ApiResponse<ReviewCreateResponse>> createReview(
            @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody ReviewCreateRequest request
    ) {
        Long userId = Long.valueOf(jwt.getSubject());
        ReviewCreateResponse response = request.status() == ReviewStatus.PUBLISHED
                ? reviewPublishService.createPublished(userId, request)
                : reviewDraftCommandService.createDraft(userId, request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success(response));
    }

    /** 임시 글을 다시 저장하거나, 작성 내용을 확정해 처음 발행한다. */
    @PutMapping("/{reviewId}")
    public ResponseEntity<ApiResponse<ReviewCreateResponse>> updateReview(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable Long reviewId,
            @Valid @RequestBody ReviewCreateRequest request
    ) {
        Long userId = Long.valueOf(jwt.getSubject());
        ReviewCreateResponse response = request.status() == ReviewStatus.DRAFT
                ? reviewDraftCommandService.updateDraft(userId, reviewId, request)
                : reviewPublishService.publish(userId, reviewId, request);
        return ResponseEntity.ok(ApiResponse.success(response));
    }
}
