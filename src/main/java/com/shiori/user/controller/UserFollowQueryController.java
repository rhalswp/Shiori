package com.shiori.user.controller;

import com.shiori.global.response.ApiResponse;
import com.shiori.user.dto.response.FollowListResponse;
import com.shiori.user.service.FollowQueryService;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Validated
@RestController
@RequestMapping("/api/v1/users/{userId}")
@RequiredArgsConstructor
public class UserFollowQueryController {

    private final FollowQueryService followQueryService;

    @GetMapping("/followers")
    public ResponseEntity<ApiResponse<FollowListResponse>>
    getFollowers(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable Long userId,
            @RequestParam(defaultValue = "0")
            @Min(0) int page,
            @RequestParam(defaultValue = "20")
            @Min(1) @Max(100) int size
    ) {
        FollowListResponse response =
                followQueryService.getFollowers(
                        userId,
                        viewerId(jwt),
                        PageRequest.of(page, size)
                );

        return ResponseEntity.ok(
                ApiResponse.success(response)
        );
    }

    @GetMapping("/followings")
    public ResponseEntity<ApiResponse<FollowListResponse>>
    getFollowings(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable Long userId,
            @RequestParam(defaultValue = "0")
            @Min(0) int page,
            @RequestParam(defaultValue = "20")
            @Min(1) @Max(100) int size
    ) {
        FollowListResponse response =
                followQueryService.getFollowings(
                        userId,
                        viewerId(jwt),
                        PageRequest.of(page, size)
                );

        return ResponseEntity.ok(
                ApiResponse.success(response)
        );
    }

    private Long viewerId(Jwt jwt) {
        if (jwt == null) {
            return null;
        }

        return Long.valueOf(jwt.getSubject());
    }
}