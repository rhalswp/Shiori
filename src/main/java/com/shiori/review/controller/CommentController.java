package com.shiori.review.controller;

import com.shiori.global.response.ApiResponse;
import com.shiori.review.dto.request.CommentUpdateRequest;
import com.shiori.review.dto.response.CommentUpdateResponse;
import com.shiori.review.service.CommentUpdateService;
import com.shiori.review.service.CommentDeleteService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.DeleteMapping;

@RestController
@RequestMapping("/api/v1/comments")
@RequiredArgsConstructor
public class CommentController {

    private final CommentUpdateService commentUpdateService;

    private final CommentDeleteService commentDeleteService;

    @PatchMapping("/{commentId}")
    public ResponseEntity<ApiResponse<CommentUpdateResponse>> update(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable Long commentId,
            @Valid @RequestBody CommentUpdateRequest request
    ) {
        Long userId = Long.valueOf(jwt.getSubject());

        CommentUpdateResponse response =
                commentUpdateService.update(
                        userId,
                        commentId,
                        request
                );

        return ResponseEntity.ok(
                ApiResponse.success(response)
        );
    }

    @DeleteMapping("/{commentId}")
    public ResponseEntity<ApiResponse<Void>> delete(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable Long commentId
    ) {
        Long userId = Long.valueOf(jwt.getSubject());

        commentDeleteService.delete(
                userId,
                commentId
        );

        return ResponseEntity.ok(
                ApiResponse.success(null)
        );
    }
}