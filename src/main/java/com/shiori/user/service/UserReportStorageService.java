package com.shiori.user.service;

import com.shiori.global.exception.BusinessException;
import com.shiori.global.exception.ErrorCode;
import com.shiori.review.entity.ReviewStatus;
import com.shiori.user.dto.response.UserReportResponse;
import com.shiori.user.entity.AiReport;
import com.shiori.user.entity.User;
import com.shiori.user.entity.UserRole;
import com.shiori.user.repository.AiReportRepository;
import com.shiori.user.repository.UserReportStatsRepository;
import com.shiori.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.annotation.Isolation;
import tools.jackson.databind.ObjectMapper;

import java.time.Clock;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class UserReportStorageService {

    private final UserRepository userRepository;
    private final AiReportRepository reportRepository;
    private final UserReportStatsRepository statsRepository;
    private final UserReportStatsService statsService;
    private final ObjectMapper objectMapper;
    private final Clock clock;

    // 잠금 대기 중 생긴 리포트를 이전 스냅샷으로 중복 생성하면 충돌로 감지
    @Transactional(isolation = Isolation.SERIALIZABLE)
    public Optional<StoredReport> findOrRefresh(Long userId) {
        if (userId == null || userId <= 0) {
            throw new BusinessException(ErrorCode.INVALID_INPUT);
        }
        // 같은 사용자의 최초 생성·갱신을 직렬화하고 외부 AI 호출 전에 잠금 해제
        User user = userRepository.findByIdForUpdate(userId)
                .filter(value -> value.getDeletedAt() == null)
                .orElseThrow(() -> new BusinessException(ErrorCode.USER_NOT_FOUND));
        if (user.getRole() == UserRole.AI) {
            return Optional.empty();
        }
        var currentIds = statsRepository.findPublishedReviewIds(userId, ReviewStatus.PUBLISHED);
        if (currentIds.size() < 5) {
            return Optional.empty();
        }
        OffsetDateTime now = now();
        Optional<AiReport> latest = reportRepository.findFirstByUserIdOrderByGeneratedAtDescIdDesc(userId);
        if (latest.isPresent()) {
            Optional<UserReportSnapshot> snapshot = readSnapshot(latest.get());
            if (snapshot.isPresent() && !isRefreshRequired(snapshot.get(), currentIds, now)) {
                return Optional.of(toStored(latest.get(), snapshot.get()));
            }
        }
        Optional<UserReportSnapshot> snapshot = statsService.createSnapshot(userId, now);
        if (snapshot.isEmpty()) {
            return Optional.empty();
        }
        AiReport saved = reportRepository.saveAndFlush(AiReport.create(user,
                objectMapper.writeValueAsString(snapshot.get()), now));
        return Optional.of(toStored(saved, snapshot.get()));
    }

    @Transactional(readOnly = true)
    public boolean isCurrent(Long userId, Long reportId) {
        return findCurrent(userId, reportId).isPresent();
    }

    @Transactional
    public boolean updateComment(Long userId, Long reportId, String comment) {
        Optional<User> user = userRepository.findByIdForUpdate(userId);
        if (user.isEmpty() || user.get().getDeletedAt() != null || user.get().getRole() == UserRole.AI) {
            return false;
        }
        Optional<AiReport> current = findCurrent(userId, reportId);
        if (current.isEmpty()) {
            return false;
        }
        current.get().completeComment(comment);
        return true;
    }

    private Optional<AiReport> findCurrent(Long userId, Long reportId) {
        Optional<User> user = userRepository.findByIdAndDeletedAtIsNull(userId);
        if (user.isEmpty() || user.get().getRole() == UserRole.AI) {
            return Optional.empty();
        }
        Optional<AiReport> latest = reportRepository.findFirstByUserIdOrderByGeneratedAtDescIdDesc(userId)
                .filter(report -> report.getId().equals(reportId) && report.getAiComment() == null);
        if (latest.isEmpty()) {
            return Optional.empty();
        }
        var currentIds = statsRepository.findPublishedReviewIds(userId, ReviewStatus.PUBLISHED);
        Optional<UserReportSnapshot> snapshot = readSnapshot(latest.get());
        if (currentIds.size() < 5 || snapshot.isEmpty()
                || isRefreshRequired(snapshot.get(), currentIds, now())) {
            return Optional.empty();
        }
        return latest;
    }

    private Optional<UserReportSnapshot> readSnapshot(AiReport report) {
        try {
            UserReportSnapshot snapshot = objectMapper.readValue(report.getReportData(), UserReportSnapshot.class);
            if (snapshot == null || snapshot.version() != 1 || snapshot.report() == null
                    || snapshot.report().generatedAt() == null || snapshot.report().expiresAt() == null
                    || snapshot.report().reviewSample() < 5
                    || !snapshot.report().generatedAt().toInstant().equals(report.getGeneratedAt().toInstant())) {
                return Optional.empty();
            }
            return Optional.of(snapshot);
        } catch (RuntimeException exception) {
            // 과거 형식이나 손상된 스냅샷은 외부에 노출하지 않고 통계부터 재생성
            return Optional.empty();
        }
    }

    private boolean isRefreshRequired(UserReportSnapshot snapshot, java.util.List<Long> currentIds,
                                      OffsetDateTime now) {
        return !snapshot.report().expiresAt().isAfter(now) || snapshot.countNewReviews(currentIds) >= 3;
    }

    private StoredReport toStored(AiReport entity, UserReportSnapshot snapshot) {
        return new StoredReport(entity.getId(), entity.getUser().getId(),
                snapshot.report().withComment(entity.getAiComment()));
    }

    private OffsetDateTime now() {
        return OffsetDateTime.now(clock.withZone(ZoneId.of("Asia/Seoul"))).truncatedTo(ChronoUnit.MICROS);
    }

    public record StoredReport(Long id, Long userId, UserReportResponse report) {
    }
}
