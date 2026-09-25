package com.shiori.review.controller;

import com.shiori.global.response.ApiResponse;
import com.shiori.review.dto.request.ReviewWriteRequest;
import com.shiori.review.dto.response.ReviewCreateResponse;
import com.shiori.review.entity.ReviewStatus;
import com.shiori.review.service.DraftService;
import com.shiori.review.service.ReviewPublishService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/reviews")
public class ReviewDraftController {

    private final DraftService draftService;
    private final ReviewPublishService publishService;

    public ReviewDraftController(
            DraftService draftService,
            ReviewPublishService publishService
    ) {
        this.draftService = draftService;
        this.publishService = publishService;
    }

    /** 인증된 사용자의 리뷰를 임시저장하거나 발행한다. */
    @PostMapping
    public ResponseEntity<
            ApiResponse<ReviewCreateResponse>
            > createReview(
            @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody
            ReviewWriteRequest request
    ) {
        Long userId =
                Long.valueOf(jwt.getSubject());

        ReviewCreateResponse response =
                request.status()
                        == ReviewStatus.PUBLISHED
                        ? publishService.publish(
                        userId,
                        request
                )
                        : createDraft(
                        userId,
                        request
                );

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(
                        ApiResponse.success(response)
                );
    }

    private ReviewCreateResponse createDraft(
            Long userId,
            ReviewWriteRequest request
    ) {
        Long reviewId = draftService.create(
                userId,
                request
        );

        return new ReviewCreateResponse(
                reviewId,
                ReviewStatus.DRAFT
        );
    }
}