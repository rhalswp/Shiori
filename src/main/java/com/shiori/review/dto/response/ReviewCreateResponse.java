package com.shiori.review.dto.response;

import com.shiori.review.entity.ReviewStatus;

/** 리뷰 등록이나 임시저장 후 생성된 글의 번호와 상태를 반환한다. */
public record ReviewCreateResponse(
        Long id,
        ReviewStatus status
) {
}
