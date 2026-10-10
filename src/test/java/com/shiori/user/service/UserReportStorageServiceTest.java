package com.shiori.user.service;

import com.shiori.global.exception.BusinessException;
import com.shiori.review.entity.ReviewStatus;
import com.shiori.user.entity.AiReport;
import com.shiori.user.entity.Gender;
import com.shiori.user.entity.User;
import com.shiori.user.entity.UserRole;
import com.shiori.user.repository.AiReportRepository;
import com.shiori.user.repository.UserReportStatsRepository;
import com.shiori.user.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;
import tools.jackson.databind.json.JsonMapper;

import java.time.Clock;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;

import static com.shiori.user.support.UserReportFixtures.*;
import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;

class UserReportStorageServiceTest {

    private final UserRepository users = mock(UserRepository.class);
    private final AiReportRepository reports = mock(AiReportRepository.class);
    private final UserReportStatsRepository stats = mock(UserReportStatsRepository.class);
    private final UserReportStatsService statsService = mock(UserReportStatsService.class);
    private final JsonMapper mapper = JsonMapper.builder().build();
    private User user;
    private UserReportStorageService service;

    @BeforeEach
    void setUp() {
        user = User.createLocal("reader@example.test", "hash", "reader", (short) 2000, Gender.NONE, 1);
        ReflectionTestUtils.setField(user, "id", 20L);
        service = serviceAt(NOW.plusMinutes(1));
    }

    @Test
    void returns204ConditionEvenWhenOldReportExists() {
        when(users.findByIdForUpdate(20L)).thenReturn(Optional.of(user));
        when(stats.findPublishedReviewIds(20L, ReviewStatus.PUBLISHED)).thenReturn(List.of(1L, 2L, 3L, 4L));
        assertThat(service.findOrRefresh(20L)).isEmpty();
        verifyNoInteractions(reports, statsService);
    }

    @Test
    void excludesAiAccountsBeforeReadingReviews() {
        ReflectionTestUtils.setField(user, "role", UserRole.AI);
        when(users.findByIdForUpdate(20L)).thenReturn(Optional.of(user));
        assertThat(service.findOrRefresh(20L)).isEmpty();
        verifyNoInteractions(stats, reports, statsService);
    }

    @Test
    void returnsExistingSnapshotForTwoNewReviews() {
        stubCurrent(List.of(1L, 2L, 3L, 4L, 5L, 6L, 7L), entity());
        assertThat(service.findOrRefresh(20L).orElseThrow().report().generatedAt()).isEqualTo(NOW);
        verifyNoInteractions(statsService);
        verify(reports, never()).saveAndFlush(any());
    }

    @Test
    void refreshesForThreeNewIdsEvenWithNoNetCountIncrease() {
        stubCurrent(List.of(4L, 5L, 6L, 7L, 8L), entity());
        when(statsService.createSnapshot(eq(20L), any())).thenReturn(Optional.of(snapshot()));
        when(reports.saveAndFlush(any())).thenAnswer(invocation -> {
            AiReport saved = invocation.getArgument(0);
            ReflectionTestUtils.setField(saved, "id", 11L);
            return saved;
        });
        assertThat(service.findOrRefresh(20L).orElseThrow().id()).isEqualTo(11L);
        verify(statsService).createSnapshot(20L, NOW.plusMinutes(1));
    }

    @Test
    void refreshesAtExactlyTwentyFourHours() {
        service = serviceAt(NOW.plusHours(24));
        stubCurrent(snapshot().reviewIds(), entity());
        when(statsService.createSnapshot(eq(20L), any())).thenReturn(Optional.empty());
        assertThat(service.findOrRefresh(20L)).isEmpty();
        verify(statsService).createSnapshot(20L, NOW.plusHours(24));
    }

    @Test
    void createsFirstSnapshotAndUsesSavedIdentity() {
        when(users.findByIdForUpdate(20L)).thenReturn(Optional.of(user));
        when(stats.findPublishedReviewIds(20L, ReviewStatus.PUBLISHED)).thenReturn(snapshot().reviewIds());
        when(reports.findFirstByUserIdOrderByGeneratedAtDescIdDesc(20L)).thenReturn(Optional.empty());
        when(statsService.createSnapshot(eq(20L), any())).thenReturn(Optional.of(snapshot()));
        when(reports.saveAndFlush(any())).thenAnswer(invocation -> {
            AiReport saved = invocation.getArgument(0);
            ReflectionTestUtils.setField(saved, "id", 10L);
            return saved;
        });
        assertThat(service.findOrRefresh(20L).orElseThrow().id()).isEqualTo(10L);
    }

    @Test
    void rejectsUnknownAndInvalidUsers() {
        when(users.findByIdForUpdate(20L)).thenReturn(Optional.empty());
        assertThrows(BusinessException.class, () -> service.findOrRefresh(20L));
        assertThrows(BusinessException.class, () -> service.findOrRefresh(0L));
        verifyNoInteractions(stats, reports, statsService);
    }

    @Test
    void refusesCommentForReplacedReport() {
        var latest = entity();
        when(users.findByIdForUpdate(20L)).thenReturn(Optional.of(user));
        when(users.findByIdAndDeletedAtIsNull(20L)).thenReturn(Optional.of(user));
        when(reports.findFirstByUserIdOrderByGeneratedAtDescIdDesc(20L)).thenReturn(Optional.of(latest));
        assertThat(service.updateComment(20L, 9L, "이전 해석")).isFalse();
        assertThat(latest.getAiComment()).isNull();
    }

    @Test
    void refusesCommentAfterThreeNewReviewsOrExpiry() {
        when(users.findByIdAndDeletedAtIsNull(20L)).thenReturn(Optional.of(user));
        when(reports.findFirstByUserIdOrderByGeneratedAtDescIdDesc(20L)).thenReturn(Optional.of(entity()));
        when(stats.findPublishedReviewIds(20L, ReviewStatus.PUBLISHED))
                .thenReturn(List.of(1L, 2L, 3L, 4L, 5L, 6L, 7L, 8L));
        assertThat(service.isCurrent(20L, 10L)).isFalse();
        service = serviceAt(NOW.plusHours(24));
        when(stats.findPublishedReviewIds(20L, ReviewStatus.PUBLISHED)).thenReturn(snapshot().reviewIds());
        assertThat(service.isCurrent(20L, 10L)).isFalse();
    }

    @Test
    void savesCommentWithoutChangingGenerationTime() {
        var latest = entity();
        when(users.findByIdForUpdate(20L)).thenReturn(Optional.of(user));
        when(users.findByIdAndDeletedAtIsNull(20L)).thenReturn(Optional.of(user));
        when(reports.findFirstByUserIdOrderByGeneratedAtDescIdDesc(20L)).thenReturn(Optional.of(latest));
        when(stats.findPublishedReviewIds(20L, ReviewStatus.PUBLISHED)).thenReturn(snapshot().reviewIds());
        assertThat(service.updateComment(20L, 10L, "통계 기반 해석")).isTrue();
        assertThat(latest.getAiComment()).isEqualTo("통계 기반 해석");
        assertThat(latest.getGeneratedAt()).isEqualTo(NOW);
    }

    @Test
    void regeneratesMalformedSnapshot() {
        var invalid = AiReport.create(user, "{}", NOW);
        ReflectionTestUtils.setField(invalid, "id", 10L);
        stubCurrent(snapshot().reviewIds(), invalid);
        when(statsService.createSnapshot(eq(20L), any())).thenReturn(Optional.empty());
        assertThat(service.findOrRefresh(20L)).isEmpty();
        verify(statsService).createSnapshot(20L, NOW.plusMinutes(1));
    }

    private void stubCurrent(List<Long> ids, AiReport report) {
        when(users.findByIdForUpdate(20L)).thenReturn(Optional.of(user));
        when(stats.findPublishedReviewIds(20L, ReviewStatus.PUBLISHED)).thenReturn(ids);
        when(reports.findFirstByUserIdOrderByGeneratedAtDescIdDesc(20L)).thenReturn(Optional.of(report));
    }

    private AiReport entity() {
        var report = AiReport.create(user, mapper.writeValueAsString(snapshot()), NOW);
        ReflectionTestUtils.setField(report, "id", 10L);
        return report;
    }

    private UserReportStorageService serviceAt(OffsetDateTime time) {
        return new UserReportStorageService(users, reports, stats, statsService, mapper,
                Clock.fixed(time.toInstant(), ZoneOffset.UTC));
    }
}
