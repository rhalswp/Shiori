package com.shiori.user.service;

import com.shiori.user.dto.response.UserReportResponse;

import java.util.HashSet;
import java.util.List;

public record UserReportSnapshot(int version, UserReportResponse report, List<Long> reviewIds) {

    public UserReportSnapshot {
        reviewIds = List.copyOf(reviewIds);
    }

    // 총 개수 증가가 아니라 새 리뷰를 세어 삭제와 신규 등록이 상쇄돼도 갱신
    public long countNewReviews(List<Long> currentIds) {
        var previous = new HashSet<>(reviewIds);
        return currentIds.stream().filter(id -> !previous.contains(id)).count();
    }
}
