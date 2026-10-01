package com.shiori.review.controller;

import com.shiori.global.response.ApiResponse;
import com.shiori.review.dto.request.ReviewWriteRequest;
import com.shiori.review.dto.response.DraftListResponse;
import com.shiori.review.dto.response.ReviewCreateResponse;
import com.shiori.review.entity.ReviewStatus;
import com.shiori.review.service.DraftService;
import com.shiori.review.service.ReviewDraftQueryService;
import com.shiori.review.service.ReviewPublishService;
import com.shiori.review.service.ReviewUpdateService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;

@RestController
@RequestMapping("/api/v1/reviews")
public class ReviewDraftController {

    private final DraftService draftService;
    private final ReviewPublishService publishService;
    private final ReviewDraftQueryService queryService;
    private final ReviewUpdateService updateService;

    public ReviewDraftController(
            DraftService draftService,
            ReviewPublishService publishService,
            ReviewUpdateService updateService,
            ReviewDraftQueryService queryService
    ) {
        this.draftService = draftService;
        this.publishService = publishService;
        this.updateService = updateService;
        this.queryService = queryService;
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

    /** 작성자의 임시글 또는 발행 리뷰를 수정한다. */
    @PutMapping("/{reviewId}")
    public ResponseEntity<
            ApiResponse<ReviewCreateResponse>
            > updateReview(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable Long reviewId,
            @Valid @RequestBody
            ReviewWriteRequest request
    ) {
        Long userId =
                Long.valueOf(jwt.getSubject());

        ReviewCreateResponse response =
                updateService.update(
                        userId,
                        reviewId,
                        request
                );

        return ResponseEntity.ok(
                ApiResponse.success(response)
        );
    }

    /** 인증된 사용자의 임시글 목록을 조회한다. */
    @GetMapping("/drafts")
    public ResponseEntity<
            ApiResponse<DraftListResponse>
            > getDrafts(
            @AuthenticationPrincipal Jwt jwt,
            @RequestParam(defaultValue = "0")
            int page,
            @RequestParam(defaultValue = "20")
            int size
    ) {
        Long userId =
                Long.valueOf(jwt.getSubject());

        DraftListResponse response =
                queryService.getMyDrafts(
                        userId,
                        page,
                        size
                );

        return ResponseEntity.ok(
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