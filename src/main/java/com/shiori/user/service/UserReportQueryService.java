package com.shiori.user.service;

import com.shiori.user.dto.response.UserReportResponse;
import com.shiori.global.exception.BusinessException;
import com.shiori.global.exception.ErrorCode;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.ConcurrencyFailureException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

@Service
@Slf4j
@RequiredArgsConstructor
public class UserReportQueryService {

    private static final int MAX_ATTEMPTS = 3;

    private final UserReportStorageService storageService;
    private final UserReportSummaryAsyncService summaryAsyncService;

    // 실패한 트랜잭션이 완전히 종료된 뒤 다음 시도를 시작해야 하므로 외부 트랜잭션 금지
    @Transactional(propagation = Propagation.NEVER)
    public Optional<UserReportResponse> findReport(Long userId) {
        var stored = findStoredReport(userId);
        if (stored.isEmpty()) {
            return Optional.empty();
        }
        if (stored.get().report().aiComment() == null) {
            summaryAsyncService.requestGeneration(stored.get());
        }
        return Optional.of(stored.get().report());
    }

    private Optional<UserReportStorageService.StoredReport> findStoredReport(Long userId) {
        for (int attempt = 1; attempt <= MAX_ATTEMPTS; attempt++) {
            try {
                return storageService.findOrRefresh(userId);
            } catch (ConcurrencyFailureException exception) {
                log.info("독서 성향 리포트 동시성 충돌: userId={}, attempt={}", userId, attempt);
            }
        }
        // 무한 재시도로 DB 부하를 키우지 않고 클라이언트가 나중에 재조회하도록 안내
        throw new BusinessException(ErrorCode.TOO_MANY_REQUESTS);
    }
}
