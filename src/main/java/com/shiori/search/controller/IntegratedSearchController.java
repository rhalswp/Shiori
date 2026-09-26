package com.shiori.search.controller;

import com.shiori.global.exception.BusinessException;
import com.shiori.global.exception.ErrorCode;
import com.shiori.global.response.ApiResponse;
import com.shiori.search.dto.request.IntegratedSearchType;
import com.shiori.search.dto.response.IntegratedSearchResponse;
import com.shiori.search.repository.SearchRequestRateLimitRepository;
import com.shiori.search.service.IntegratedSearchService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/search")
public class IntegratedSearchController {

    private final IntegratedSearchService integratedSearchService;
    private final SearchRequestRateLimitRepository rateLimitRepository;

    public IntegratedSearchController(
            IntegratedSearchService integratedSearchService,
            SearchRequestRateLimitRepository rateLimitRepository
    ) {
        this.integratedSearchService = integratedSearchService;
        this.rateLimitRepository = rateLimitRepository;
    }

    @GetMapping
    public ResponseEntity<ApiResponse<IntegratedSearchResponse>> search(
            @RequestParam String keyword,
            @RequestParam(defaultValue = "BOOK")
            IntegratedSearchType type,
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

        IntegratedSearchResponse response =
                integratedSearchService.search(
                        keyword,
                        type,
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