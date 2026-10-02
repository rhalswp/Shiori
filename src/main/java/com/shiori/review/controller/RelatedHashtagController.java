package com.shiori.review.controller;

import com.shiori.global.response.ApiResponse;
import com.shiori.review.dto.response.RelatedHashtagsResponse;
import com.shiori.review.service.RelatedHashtagService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/hashtags")
@RequiredArgsConstructor
public class RelatedHashtagController {

    private final RelatedHashtagService relatedHashtagService;

    @GetMapping("/related")
    public ResponseEntity<ApiResponse<RelatedHashtagsResponse>> getRelated(
            @RequestParam String name
    ) {
        RelatedHashtagsResponse response =
                relatedHashtagService.getRelated(name);

        return ResponseEntity.ok(ApiResponse.success(response));
    }
}