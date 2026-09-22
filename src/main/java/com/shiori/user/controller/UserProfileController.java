package com.shiori.user.controller;

import com.shiori.global.response.ApiResponse;
import com.shiori.user.dto.request.UpdateMyProfileRequest;
import com.shiori.user.dto.response.MyProfileResponse;
import com.shiori.user.service.UserProfileService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/users")
public class UserProfileController {

    private final UserProfileService userProfileService;

    public UserProfileController(
            UserProfileService userProfileService
    ) {
        this.userProfileService = userProfileService;
    }

    @GetMapping("/me")
    public ResponseEntity<ApiResponse<MyProfileResponse>>
    getMyProfile(
            @AuthenticationPrincipal Jwt jwt
    ) {
        Long userId = Long.parseLong(jwt.getSubject());

        MyProfileResponse response =
                userProfileService.getMyProfile(
                        userId
                );

        return ResponseEntity.ok(
                ApiResponse.success(response)
        );
    }

    @PatchMapping("/me")
    public ResponseEntity<ApiResponse<MyProfileResponse>>
    updateMyProfile(
            @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody UpdateMyProfileRequest request
    ) {
        Long userId = Long.parseLong(jwt.getSubject());

        MyProfileResponse response =
                userProfileService.updateMyProfile(
                        userId,
                        request
                );

        return ResponseEntity.ok(
                ApiResponse.success(response)
        );
    }
}
