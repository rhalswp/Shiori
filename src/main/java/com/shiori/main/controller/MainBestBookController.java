package com.shiori.main.controller;

import com.shiori.global.exception.BusinessException;
import com.shiori.global.exception.ErrorCode;
import com.shiori.global.response.ApiResponse;
import com.shiori.main.dto.response.BestBooksResponse;
import com.shiori.main.service.MainBestBookService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/main")
@RequiredArgsConstructor
public class MainBestBookController {

    private final MainBestBookService bestBookService;

    @GetMapping("/best-books")
    public ResponseEntity<ApiResponse<BestBooksResponse>> getBestBooks(
            @RequestParam(required = false) Long genreId,
            @RequestParam(required = false) Long emotionId
    ) {
        if ((genreId == null) == (emotionId == null)
                || (genreId != null && genreId <= 0)
                || (emotionId != null && emotionId <= 0)) {
            throw new BusinessException(ErrorCode.INVALID_INPUT);
        }

        BestBooksResponse response = genreId != null
                ? bestBookService.getByGenre(genreId)
                : bestBookService.getByEmotion(emotionId);

        return ResponseEntity.ok(ApiResponse.success(response));
    }
}