package com.shiori.book.controller;

import com.shiori.book.dto.response.BookReadResponse;
import com.shiori.book.service.BookReadCommandService;
import com.shiori.global.response.ApiResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/books/{bookId}/read")
public class BookReadController {

    private final BookReadCommandService readService;

    @PostMapping
    public ResponseEntity<ApiResponse<BookReadResponse>> markRead(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable Long bookId
    ) {
        Long userId = Long.valueOf(
                jwt.getSubject()
        );

        BookReadResponse response =
                readService.markRead(
                        userId,
                        bookId
                );

        return ResponseEntity.ok(
                ApiResponse.success(response)
        );
    }
}