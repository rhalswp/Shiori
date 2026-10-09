package com.shiori.book.controller;

import com.shiori.book.dto.response.BookReportResponse;
import com.shiori.book.service.BookReportQueryService;
import com.shiori.global.response.ApiResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/books")
public class BookReportController {

    private final BookReportQueryService reportService;

    @GetMapping("/{bookId}/report")
    public ResponseEntity<ApiResponse<BookReportResponse>> findReport(@PathVariable Long bookId) {
        return ResponseEntity.ok(ApiResponse.success(reportService.findReport(bookId)));
    }
}
