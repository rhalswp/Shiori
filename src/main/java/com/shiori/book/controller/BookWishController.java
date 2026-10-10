package com.shiori.book.controller;

import com.shiori.book.service.BookWishService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
@RequestMapping(
        "/api/v1/books/{bookId}/wish"
)
public class BookWishController {

    private final BookWishService bookWishService;

    @PostMapping
    public ResponseEntity<Void> save(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable Long bookId
    ) {
        Long userId = Long.valueOf(
                jwt.getSubject()
        );

        bookWishService.save(
                userId,
                bookId
        );

        return ResponseEntity.noContent()
                .build();
    }

    @DeleteMapping
    public ResponseEntity<Void> remove(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable Long bookId
    ) {
        Long userId = Long.valueOf(
                jwt.getSubject()
        );

        bookWishService.remove(
                userId,
                bookId
        );

        return ResponseEntity.noContent()
                .build();
    }
}