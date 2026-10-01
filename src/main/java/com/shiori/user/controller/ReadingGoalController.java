package com.shiori.user.controller;

import com.shiori.global.response.ApiResponse;
import com.shiori.user.dto.response.ReadingGoalResponse;
import com.shiori.user.service.ReadingGoalService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/users/me/goal")
public class ReadingGoalController {

    private final ReadingGoalService readingGoalService;

    public ReadingGoalController(
            ReadingGoalService readingGoalService
    ) {
        this.readingGoalService = readingGoalService;
    }

    @GetMapping
    public ResponseEntity<ApiResponse<ReadingGoalResponse>>
    getGoal(
            @AuthenticationPrincipal Jwt jwt
    ) {
        Long userId = Long.valueOf(jwt.getSubject());

        ReadingGoalResponse response =
                readingGoalService.getGoal(userId);

        return ResponseEntity.ok(
                ApiResponse.success(response)
        );
    }
}