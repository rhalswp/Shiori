package com.shiori.review.dto.response;

import java.util.List;

/** 임시 글 목록과 다음 페이지 존재 여부를 반환한다. */
public record DraftListResponse(List<DraftSummaryResponse> content, boolean hasNext) {
}
