package com.shiori.review.controller;

import com.shiori.global.response.ApiResponse;
import com.shiori.review.dto.response.DraftListResponse;
import com.shiori.review.service.ReviewDraftQueryService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/reviews")
@RequiredArgsConstructor
public class ReviewDraftController {

    private final ReviewDraftQueryService reviewDraftQueryService;

    /** 인증 토큰의 사용자 번호를 이용해 본인의 임시저장 목록을 반환한다. */
    @GetMapping("/drafts")
    public ResponseEntity<ApiResponse<DraftListResponse>> getMyDrafts(
            @AuthenticationPrincipal Jwt jwt,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        Long userId = Long.valueOf(jwt.getSubject());
        return ResponseEntity.ok(
                ApiResponse.success(reviewDraftQueryService.getMyDrafts(userId, page, size))
        );
    }
}
