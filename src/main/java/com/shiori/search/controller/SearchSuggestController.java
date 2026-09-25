package com.shiori.search.controller;

import com.shiori.global.response.ApiResponse;
import com.shiori.search.dto.response.SearchSuggestResponse;
import com.shiori.search.service.SearchSuggestService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/search")
public class SearchSuggestController {

    private final SearchSuggestService searchSuggestService;

    public SearchSuggestController(
            SearchSuggestService searchSuggestService
    ) {
        this.searchSuggestService = searchSuggestService;
    }

    @GetMapping("/suggest")
    public ResponseEntity<ApiResponse<SearchSuggestResponse>> suggest(
            @RequestParam String keyword
    ) {
        SearchSuggestResponse response =
                searchSuggestService.suggest(keyword);

        return ResponseEntity.ok(
                ApiResponse.success(response)
        );
    }
}