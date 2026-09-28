package com.shiori.main.controller;

import com.shiori.global.exception.BusinessException;
import com.shiori.global.exception.ErrorCode;
import com.shiori.global.response.ApiResponse;
import com.shiori.main.dto.response.CuratedReviewsResponse;
import com.shiori.main.service.MainCurationService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/main")
@RequiredArgsConstructor
public class MainCurationController {

    private final MainCurationService curationService;

    @GetMapping("/curation")
    public ResponseEntity<ApiResponse<CuratedReviewsResponse>> getCuration(
            @RequestParam(required = false) String type,
            @RequestParam(required = false) Long targetId
    ) {
        if (targetId == null || targetId <= 0
                || (!"GENRE".equals(type) && !"EMOTION".equals(type))) {
            throw new BusinessException(ErrorCode.INVALID_INPUT);
        }

        CuratedReviewsResponse response = "GENRE".equals(type)
                ? curationService.getByGenre(targetId)
                : curationService.getByEmotion(targetId);

        return ResponseEntity.ok(ApiResponse.success(response));
    }
}