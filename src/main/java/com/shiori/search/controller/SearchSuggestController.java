package com.shiori.search.controller;

import com.shiori.global.response.ApiResponse;
import com.shiori.search.dto.response.SearchSuggestResponse;
import com.shiori.search.service.SearchSuggestService;
import com.shiori.global.exception.BusinessException;
import com.shiori.global.exception.ErrorCode;
import com.shiori.search.repository.SearchRequestRateLimitRepository;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import jakarta.servlet.http.HttpServletRequest;

@RestController
@RequestMapping("/api/v1/search")
public class SearchSuggestController {

    private final SearchSuggestService searchSuggestService;

    private final SearchRequestRateLimitRepository rateLimitRepository;

    public SearchSuggestController(
            SearchSuggestService searchSuggestService,
            SearchRequestRateLimitRepository rateLimitRepository
    ) {
        this.searchSuggestService = searchSuggestService;
        this.rateLimitRepository = rateLimitRepository;
    }

    @GetMapping("/suggest")
    public ResponseEntity<ApiResponse<SearchSuggestResponse>> suggest(
            @RequestParam String keyword,
            HttpServletRequest request
    ) {
        if (!rateLimitRepository.isAllowed(
                request.getRemoteAddr()
        )) {
            throw new BusinessException(
                    ErrorCode.TOO_MANY_REQUESTS
            );
        }

        SearchSuggestResponse response =
                searchSuggestService.suggest(keyword);

        return ResponseEntity.ok(
                ApiResponse.success(response)
        );
    }
}