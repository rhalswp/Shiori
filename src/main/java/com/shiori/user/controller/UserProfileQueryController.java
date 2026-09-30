package com.shiori.user.controller;

import com.shiori.global.response.ApiResponse;
import com.shiori.user.dto.response.UserProfileResponse;
import com.shiori.user.service.UserProfileQueryService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/users")
public class UserProfileQueryController {

    private final UserProfileQueryService profileQueryService;

    public UserProfileQueryController(
            UserProfileQueryService profileQueryService
    ) {
        this.profileQueryService = profileQueryService;
    }

    @GetMapping("/{userId}")
    public ResponseEntity<ApiResponse<UserProfileResponse>>
    getProfile(
            @PathVariable Long userId,
            @AuthenticationPrincipal Jwt jwt
    ) {
        Long viewerId = jwt == null
                ? null
                : Long.valueOf(jwt.getSubject());

        UserProfileResponse response =
                profileQueryService.getProfile(
                        userId,
                        viewerId
                );

        return ResponseEntity.ok(
                ApiResponse.success(response)
        );
    }
}