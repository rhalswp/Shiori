package com.shiori.user.controller;

import com.shiori.global.response.ApiResponse;
import com.shiori.user.dto.response.FollowResponse;
import com.shiori.user.service.FollowService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/users/{userId}/follow")
public class UserFollowController {

    private final FollowService followService;

    public UserFollowController(
            FollowService followService
    ) {
        this.followService = followService;
    }

    @PostMapping
    public ResponseEntity<ApiResponse<FollowResponse>>
    follow(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable Long userId
    ) {
        Long followerId = Long.valueOf(
                jwt.getSubject()
        );

        FollowResponse response =
                followService.follow(
                        followerId,
                        userId
                );

        return ResponseEntity.ok(
                ApiResponse.success(response)
        );
    }

    @DeleteMapping
    public ResponseEntity<ApiResponse<FollowResponse>>
    unfollow(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable Long userId
    ) {
        Long followerId = Long.valueOf(
                jwt.getSubject()
        );

        FollowResponse response =
                followService.unfollow(
                        followerId,
                        userId
                );

        return ResponseEntity.ok(
                ApiResponse.success(response)
        );
    }
}