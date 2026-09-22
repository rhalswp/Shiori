package com.shiori.review.dto.request;

import com.shiori.review.entity.ReviewStatus;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.util.List;

/** 임시저장과 발행 요청에 공통으로 사용하는 입력값이다. */
public record ReviewWriteRequest(
        @Size(max = 200, message = "제목은 200자 이하여야 합니다.")
        String title,
        String content,
        @Positive(message = "도서 ID는 양수여야 합니다.")
        Long bookId,
        String isbn,
        @Min(value = 1, message = "별점은 1점 이상이어야 합니다.")
        @Max(value = 10, message = "별점은 10점 이하여야 합니다.")
        Short rating,
        List<@NotNull @Positive Long> emotionIds,
        @Size(max = 10, message = "해시태그는 최대 10개까지 등록할 수 있습니다.")
        List<@NotBlank String> hashtags,
        @Size(max = 10, message = "사진은 최대 10장까지 등록할 수 있습니다.")
        List<@NotNull @Positive Long> imageIds,
        @Positive(message = "대표 사진 ID는 양수여야 합니다.")
        Long thumbnailImageId,
        @NotNull(message = "리뷰 상태를 선택해 주세요.")
        ReviewStatus status
) {
}
