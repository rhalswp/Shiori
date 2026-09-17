package com.shiori.review.dto.request;

import com.shiori.review.entity.ReviewStatus;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.util.List;

/** 임시저장과 발행에서 공통으로 사용하는 리뷰 등록 요청이다. */
public record ReviewCreateRequest(
        @Size(max = 200) String title,
        String content,
        @Positive Long bookId,
        String isbn,
        @Min(1) @Max(10) Short rating,
        List<@Positive Long> emotionIds,
        @Size(max = 10) List<@NotBlank @Size(max = 50) String> hashtags,
        @Size(max = 10) List<@Positive Long> imageIds,
        @Positive Long thumbnailImageId,
        @NotNull ReviewStatus status
) {
}
