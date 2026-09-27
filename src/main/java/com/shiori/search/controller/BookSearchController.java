package com.shiori.search.controller;

import com.shiori.global.exception.BusinessException;
import com.shiori.global.exception.ErrorCode;
import com.shiori.global.response.ApiResponse;
import com.shiori.search.dto.response.BookSearchResponse;
import com.shiori.search.repository.SearchRequestRateLimitRepository;
import com.shiori.search.service.BookSearchService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/books")
public class BookSearchController {

    private final BookSearchService bookSearchService;
    private final SearchRequestRateLimitRepository rateLimitRepository;

    public BookSearchController(
            BookSearchService bookSearchService,
            SearchRequestRateLimitRepository rateLimitRepository
    ) {
        this.bookSearchService = bookSearchService;
        this.rateLimitRepository = rateLimitRepository;
    }

    @GetMapping
    public ResponseEntity<ApiResponse<BookSearchResponse>> searchBooks(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) List<Long> genreIds,
            @RequestParam(required = false) List<Long> emotionIds,
            @RequestParam(required = false) String sort,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "12") int size,
            HttpServletRequest request
    ) {
        if (!rateLimitRepository.isPageAllowed(
                request.getRemoteAddr()
        )) {
            throw new BusinessException(
                    ErrorCode.TOO_MANY_REQUESTS
            );
        }

        BookSearchResponse response =
                bookSearchService.search(
                        keyword,
                        genreIds,
                        emotionIds,
                        sort,
                        page,
                        size
                );

        return ResponseEntity.ok(
                ApiResponse.success(response)
        );
    }
}