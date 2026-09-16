package com.shiori.meta.controller;

import com.shiori.global.response.ApiResponse;
import com.shiori.meta.dto.response.EmotionListResponse;
import com.shiori.meta.dto.response.GenreListResponse;
import com.shiori.meta.service.MetaService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/meta")
@RequiredArgsConstructor
public class MetaController {

    private final MetaService metaService;

    @GetMapping("/genres")
    public ResponseEntity<ApiResponse<GenreListResponse>>
    getGenres() {
        GenreListResponse response =
                metaService.getGenres();

        return ResponseEntity.ok(
                ApiResponse.success(response)
        );
    }

    @GetMapping("/emotions")
    public ResponseEntity<ApiResponse<EmotionListResponse>>
    getEmotions() {
        EmotionListResponse response =
                metaService.getEmotions();

        return ResponseEntity.ok(
                ApiResponse.success(response)
        );
    }
}