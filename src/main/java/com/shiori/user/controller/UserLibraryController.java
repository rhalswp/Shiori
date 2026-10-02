package com.shiori.user.controller;

import com.shiori.global.response.ApiResponse;
import com.shiori.user.dto.request.LibraryType;
import com.shiori.user.dto.response.LibraryListResponse;
import com.shiori.user.service.LibraryQueryService;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Validated
@RestController
@RequestMapping("/api/v1/users/me/library")
@RequiredArgsConstructor
public class UserLibraryController {

    private final LibraryQueryService libraryQueryService;

    @GetMapping
    public ResponseEntity<ApiResponse<LibraryListResponse>>
    getLibrary(
            @AuthenticationPrincipal Jwt jwt,
            @RequestParam LibraryType type,
            @RequestParam(defaultValue = "0")
            @Min(0) int page,
            @RequestParam(defaultValue = "12")
            @Min(1) @Max(100) int size
    ) {
        Long userId = Long.valueOf(jwt.getSubject());

        LibraryListResponse response =
                libraryQueryService.getLibrary(
                        userId,
                        type,
                        PageRequest.of(page, size)
                );

        return ResponseEntity.ok(
                ApiResponse.success(response)
        );
    }
}