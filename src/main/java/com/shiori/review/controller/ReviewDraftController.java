package com.shiori.review.controller;

import com.shiori.global.response.ApiResponse;
import com.shiori.review.dto.request.ReviewWriteRequest;
import com.shiori.review.dto.response.DraftCreateResponse;
import com.shiori.review.dto.response.DraftListResponse;
import com.shiori.review.service.DraftService;
import com.shiori.review.service.ReviewDraftQueryService;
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

@RestController
@RequestMapping("/api/v1/reviews")
public class ReviewDraftController {

    private final DraftService draftService;
    private final ReviewDraftQueryService queryService;

    public ReviewDraftController(
            DraftService draftService,
            ReviewDraftQueryService queryService
    ) {
        this.draftService = draftService;
        this.queryService = queryService;
    }

    /** 인증된 사용자의 새 리뷰 임시글을 생성한다. */
    @PostMapping
    public ResponseEntity<ApiResponse<DraftCreateResponse>> createDraft(
            @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody ReviewWriteRequest request
    ) {
        Long userId = Long.valueOf(jwt.getSubject());
        Long reviewId = draftService.create(
                userId,
                request
        );

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(
                        ApiResponse.success(
                                DraftCreateResponse.of(reviewId)
                        )
                );
    }

    /** 인증된 사용자의 임시글 목록을 조회한다. */
    @GetMapping("/drafts")
    public ResponseEntity<ApiResponse<DraftListResponse>> getDrafts(
            @AuthenticationPrincipal Jwt jwt,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        Long userId = Long.valueOf(jwt.getSubject());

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
}