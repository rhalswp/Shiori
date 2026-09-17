package com.shiori.review.controller;

import com.shiori.global.response.ApiResponse;
import com.shiori.review.dto.request.ReviewCreateRequest;
import com.shiori.review.dto.response.ReviewCreateResponse;
import com.shiori.review.service.ReviewDraftCommandService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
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
@RequiredArgsConstructor
public class ReviewCreateController {

    private final ReviewDraftCommandService reviewDraftCommandService;

    /** 로그인한 사용자의 임시 글을 만들고 새 글 번호를 반환한다. */
    @PostMapping
    public ResponseEntity<ApiResponse<ReviewCreateResponse>> createDraft(
            @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody ReviewCreateRequest request
    ) {
        Long userId = Long.valueOf(jwt.getSubject());
        ReviewCreateResponse response = reviewDraftCommandService.createDraft(userId, request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success(response));
    }
}
