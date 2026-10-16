package com.shiori.book.controller;

import com.shiori.book.dto.response.BookDetailResponse;
import com.shiori.book.service.BookDetailService;
import com.shiori.book.service.BookViewService;
import com.shiori.book.support.BookViewClientIpResolver;
import com.shiori.global.response.ApiResponse;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/books")
public class BookDetailController {

    private final BookDetailService bookDetailService;
    private final BookViewService bookViewService;
    private final BookViewClientIpResolver clientIpResolver;

    public BookDetailController(
            BookDetailService bookDetailService,
            BookViewService bookViewService,
            BookViewClientIpResolver clientIpResolver
    ) {
        this.bookDetailService = bookDetailService;
        this.bookViewService = bookViewService;
        this.clientIpResolver = clientIpResolver;
    }

    @GetMapping("/{bookId}")
    public ResponseEntity<ApiResponse<BookDetailResponse>> getDetail(
            @PathVariable Long bookId,
            @AuthenticationPrincipal Jwt jwt,
            HttpServletRequest request
    ) {
        Long viewerId = jwt == null
                ? null
                : Long.valueOf(jwt.getSubject());

        String viewerKey = viewerId == null
                ? "ip:" + clientIpResolver.resolve(request)
                : "user:" + viewerId;

        bookViewService.record(
                bookId,
                viewerKey
        );

        BookDetailResponse detail =
                bookDetailService.getDetail(
                        bookId,
                        viewerId
                );

        return ResponseEntity.ok(
                ApiResponse.success(detail)
        );
    }
}