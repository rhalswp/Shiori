package com.shiori.sentence.controller;

import com.shiori.global.response.ApiResponse;
import com.shiori.sentence.dto.request.SentenceCreateRequest;
import com.shiori.sentence.dto.response.SentenceCreateResponse;
import com.shiori.sentence.service.SentenceCreateService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/users/me/sentences")
@RequiredArgsConstructor
public class MySentenceController {

    private final SentenceCreateService sentenceService;

    @PostMapping
    public ResponseEntity<
            ApiResponse<SentenceCreateResponse>
            > create(
            @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody
            SentenceCreateRequest request
    ) {
        Long userId = Long.valueOf(
                jwt.getSubject()
        );

        SentenceCreateResponse response =
                sentenceService.create(
                        userId,
                        request
                );

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(
                        ApiResponse.success(response)
                );
    }
}