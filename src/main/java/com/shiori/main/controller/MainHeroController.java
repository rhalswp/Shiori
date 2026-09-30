package com.shiori.main.controller;

import com.shiori.global.response.ApiResponse;
import com.shiori.main.dto.response.MainHeroCommonResponse;
import com.shiori.main.service.MainHeroService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/main")
@RequiredArgsConstructor
public class MainHeroController {

    private final MainHeroService heroService;

    @GetMapping("/hero/common")
    public ResponseEntity<ApiResponse<MainHeroCommonResponse>> getCommonHero() {
        return ResponseEntity.ok(
                ApiResponse.success(heroService.getCommonResponse())
        );
    }
}