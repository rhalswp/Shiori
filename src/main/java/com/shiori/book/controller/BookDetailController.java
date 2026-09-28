package com.shiori.book.controller;

import com.shiori.book.dto.response.BookDetailResponse;
import com.shiori.book.service.BookDetailService;
import com.shiori.book.service.BookViewIdentityService;
import com.shiori.book.service.BookViewService;
import com.shiori.global.response.ApiResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpHeaders;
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
    private final BookViewIdentityService identityService;

    public BookDetailController(
            BookDetailService bookDetailService,
            BookViewService bookViewService,
            BookViewIdentityService identityService
    ) {
        this.bookDetailService = bookDetailService;
        this.bookViewService = bookViewService;
        this.identityService = identityService;
    }

    @GetMapping("/{bookId}")
    public ResponseEntity<ApiResponse<BookDetailResponse>> getDetail(
            @PathVariable Long bookId,
            @AuthenticationPrincipal Jwt jwt,
            HttpServletRequest request,
            HttpServletResponse response
    ) {
        Long viewerId = jwt == null
                ? null
                : Long.valueOf(jwt.getSubject());

        BookViewIdentityService.Identity identity =
                identityService.resolve(
                        viewerId,
                        request
                );

        if (identity.cookie() != null) {
            response.addHeader(
                    HttpHeaders.SET_COOKIE,
                    identity.cookie().toString()
            );
        }

        bookViewService.record(
                bookId,
                identity.viewerKey()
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