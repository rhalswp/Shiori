package com.shiori.user.controller;

import com.shiori.auth.dto.request.NicknameCheckRequest;
import com.shiori.auth.dto.response.NicknameCheckResponse;
import com.shiori.global.response.ApiResponse;
import com.shiori.user.dto.request.UpdateMyProfileRequest;
import com.shiori.user.dto.request.UpdatePasswordRequest;
import com.shiori.user.dto.response.MyProfileResponse;
import com.shiori.user.service.UserProfileService;
import com.shiori.user.dto.response.ProfileImageResponse;
import com.shiori.user.service.ProfileImageService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/v1/users")
public class UserProfileController {

    private final UserProfileService userProfileService;
    private final ProfileImageService profileImageService;

    public UserProfileController(
            UserProfileService userProfileService,
            ProfileImageService profileImageService
    ) {
        this.userProfileService = userProfileService;
        this.profileImageService = profileImageService;
    }

    @PostMapping(
            value = "/me/profile-image",
            consumes = MediaType.MULTIPART_FORM_DATA_VALUE
    )
    public ResponseEntity<ApiResponse<ProfileImageResponse>>
    updateProfileImage(
            @AuthenticationPrincipal Jwt jwt,
            @RequestPart("file") MultipartFile file
    ) {
        Long userId = Long.parseLong(jwt.getSubject());

        ProfileImageResponse response =
                profileImageService.update(
                        userId,
                        file
                );

        return ResponseEntity.ok(
                ApiResponse.success(response)
        );
    }
    
    @GetMapping("/me/nickname/check")
    public ResponseEntity<ApiResponse<NicknameCheckResponse>>
    checkNickname(
            @AuthenticationPrincipal Jwt jwt,
            @Valid @ModelAttribute NicknameCheckRequest request
    ) {
        Long userId = Long.parseLong(jwt.getSubject());

        NicknameCheckResponse response =
                userProfileService.checkNickname(
                        userId,
                        request.nickname()
                );

        return ResponseEntity.ok(
                ApiResponse.success(response)
        );
    }

    @GetMapping("/me")
    public ResponseEntity<ApiResponse<MyProfileResponse>>
    getMyProfile(
            @AuthenticationPrincipal Jwt jwt
    ) {
        Long userId = Long.parseLong(jwt.getSubject());

        MyProfileResponse response =
                userProfileService.getMyProfile(userId);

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

    @PatchMapping("/me/password")
    public ResponseEntity<ApiResponse<Void>>
    updatePassword(
            @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody UpdatePasswordRequest request,
            HttpServletRequest httpRequest
    ) {
        Long userId = Long.parseLong(jwt.getSubject());

        userProfileService.updatePassword(
                userId,
                request,
                httpRequest.getRemoteAddr()
        );

        return ResponseEntity.ok(
                ApiResponse.success(null)
        );
    }

    @DeleteMapping("/me")
    public ResponseEntity<ApiResponse<Void>>
    withdraw(
            @AuthenticationPrincipal Jwt jwt
    ) {
        Long userId = Long.parseLong(jwt.getSubject());

        userProfileService.withdraw(userId);

        return ResponseEntity.ok(
                ApiResponse.success(null)
        );
    }
}