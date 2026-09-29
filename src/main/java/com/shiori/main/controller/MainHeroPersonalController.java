package com.shiori.main.controller;

import com.shiori.global.response.ApiResponse;
import com.shiori.main.dto.response.MainHeroPersonalResponse;
import com.shiori.main.service.RecommendationQueryService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/main/hero")
@RequiredArgsConstructor
public class MainHeroPersonalController {

    private final RecommendationQueryService recommendationQueryService;

    @GetMapping("/personal")
    public ResponseEntity<ApiResponse<MainHeroPersonalResponse>> getPersonal(
            @AuthenticationPrincipal Jwt jwt
    ) {
        Long userId = Long.valueOf(jwt.getSubject());

        MainHeroPersonalResponse data = recommendationQueryService
                .findHeroRecommendation(userId)
                .map(MainHeroPersonalResponse::from)
                .orElse(null);

        return ResponseEntity.ok(ApiResponse.success(data));
    }
}