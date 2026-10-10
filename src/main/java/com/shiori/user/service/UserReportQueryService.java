package com.shiori.user.service;

import com.shiori.user.dto.response.UserReportResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.Optional;

@Service
@RequiredArgsConstructor
public class UserReportQueryService {

    private final UserReportStorageService storageService;
    private final UserReportSummaryAsyncService summaryAsyncService;

    public Optional<UserReportResponse> findReport(Long userId) {
        var stored = storageService.findOrRefresh(userId);
        if (stored.isEmpty()) {
            return Optional.empty();
        }
        if (stored.get().report().aiComment() == null) {
            summaryAsyncService.requestGeneration(stored.get());
        }
        return Optional.of(stored.get().report());
    }
}
