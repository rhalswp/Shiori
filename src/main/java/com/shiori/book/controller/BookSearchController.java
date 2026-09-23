package com.shiori.book.controller;

import com.shiori.book.dto.response.ExternalBookSearchResponse;
import com.shiori.book.service.BookSearchService;
import com.shiori.global.response.ApiResponse;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/books")
public class BookSearchController {

    private final BookSearchService bookSearchService;

    public BookSearchController(
            BookSearchService bookSearchService
    ) {
        this.bookSearchService = bookSearchService;
    }

    /** 리뷰 작성 화면에서 선택할 도서를 검색한다. */
    @GetMapping("/search/external")
    public ResponseEntity<
            ApiResponse<ExternalBookSearchResponse>
            > searchExternal(
            @RequestParam(required = false)
            String keyword
    ) {
        ExternalBookSearchResponse response =
                bookSearchService.searchExternal(keyword);

        return ResponseEntity.ok(
                ApiResponse.success(response)
        );
    }
}