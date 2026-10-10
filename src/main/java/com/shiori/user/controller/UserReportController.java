package com.shiori.user.controller;

import com.shiori.global.response.ApiResponse;
import com.shiori.user.dto.response.UserReportResponse;
import com.shiori.user.service.UserReportQueryService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/users/{userId}/report")
public class UserReportController {

    private final UserReportQueryService reportService;

    @GetMapping
    public ResponseEntity<ApiResponse<UserReportResponse>> findReport(@PathVariable Long userId) {
        return reportService.findReport(userId)
                .map(report -> ResponseEntity.ok(ApiResponse.success(report)))
                .orElseGet(() -> ResponseEntity.noContent().build());
    }
}
