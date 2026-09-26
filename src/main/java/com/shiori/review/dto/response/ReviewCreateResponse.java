package com.shiori.review.dto.response;

import com.shiori.review.entity.ReviewStatus;

/** 생성된 리뷰의 ID와 상태를 반환한다. */
public record ReviewCreateResponse(
        Long id,
        ReviewStatus status
) {
}