package com.shiori.review.dto.response;

import com.shiori.review.entity.ReviewStatus;

/** 새로 생성된 리뷰 임시글의 식별 정보다. */
public record DraftCreateResponse(
        Long id,
        ReviewStatus status
) {
    public static DraftCreateResponse of(Long id) {
        return new DraftCreateResponse(id, ReviewStatus.DRAFT);
    }
}
