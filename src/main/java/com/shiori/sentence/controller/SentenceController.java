package com.shiori.sentence.controller;

import com.shiori.global.response.ApiResponse;
import com.shiori.sentence.service.SentenceDeleteService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/sentences")
@RequiredArgsConstructor
public class SentenceController {

    private final SentenceDeleteService deleteService;

    @DeleteMapping("/{sentenceId}")
    public ResponseEntity<ApiResponse<Void>> delete(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable Long sentenceId
    ) {
        Long userId = Long.valueOf(
                jwt.getSubject()
        );

        deleteService.delete(
                userId,
                sentenceId
        );

        return ResponseEntity.ok(
                ApiResponse.success(null)
        );
    }
}