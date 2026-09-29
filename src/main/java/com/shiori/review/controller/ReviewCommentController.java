package com.shiori.review.controller;

import com.shiori.global.response.ApiResponse;
import com.shiori.review.dto.request.CommentCreateRequest;
import com.shiori.review.dto.response.CommentCreateResponse;
import com.shiori.review.dto.response.CommentListResponse;
import com.shiori.review.service.CommentCreateService;
import com.shiori.review.service.CommentQueryService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping(
        "/api/v1/reviews/{reviewId}/comments"
)
public class ReviewCommentController {

    private final CommentCreateService commentCreateService;
    private final CommentQueryService commentQueryService;

    public ReviewCommentController(
            CommentCreateService commentCreateService,
            CommentQueryService commentQueryService
    ) {
        this.commentCreateService = commentCreateService;
        this.commentQueryService = commentQueryService;
    }

    @GetMapping
    public ResponseEntity<ApiResponse<CommentListResponse>>
    getComments(
            @PathVariable Long reviewId,
            @AuthenticationPrincipal Jwt jwt
    ) {
        Long viewerId = jwt == null
                ? null
                : Long.valueOf(jwt.getSubject());

        CommentListResponse response =
                commentQueryService.getComments(
                        reviewId,
                        viewerId
                );

        return ResponseEntity.ok(
                ApiResponse.success(response)
        );
    }

    @PostMapping
    public ResponseEntity<
            ApiResponse<CommentCreateResponse>
            > create(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable Long reviewId,
            @Valid @RequestBody
            CommentCreateRequest request
    ) {
        Long userId =
                Long.valueOf(jwt.getSubject());

        CommentCreateResponse response =
                commentCreateService.create(
                        userId,
                        reviewId,
                        request
                );

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(
                        ApiResponse.success(response)
                );
    }
}