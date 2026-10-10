package com.shiori.user.service;

import com.shiori.review.entity.ReviewStatus;
import com.shiori.user.repository.UserReportStatsRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageRequest;

import java.time.OffsetDateTime;
import java.util.List;

import static com.shiori.user.support.UserReportFixtures.*;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class UserReportStatsServiceTest {

    @Mock private UserReportStatsRepository repository;
    @InjectMocks private UserReportStatsService service;

    @Test
    void returnsEmptyWithoutRunningChartsBelowFiveReviews() {
        when(repository.findPublishedReviewIds(20L, ReviewStatus.PUBLISHED))
                .thenReturn(List.of(1L, 2L, 3L, 4L));
        assertThat(service.createSnapshot(20L, NOW)).isEmpty();
        verify(repository).findPublishedReviewIds(20L, ReviewStatus.PUBLISHED);
        verifyNoMoreInteractions(repository);
    }

    @Test
    void fillsTwelveMonthsAndUsesReviewBasedGenreDenominator() {
        when(repository.findPublishedReviewIds(20L, ReviewStatus.PUBLISHED)).thenReturn(snapshot().reviewIds());
        var month = mock(UserReportStatsRepository.MonthlyGroup.class);
        when(month.getMonth()).thenReturn("2026-10");
        when(month.getCount()).thenReturn(2L);
        when(repository.findMonthlyReads(eq(20L), any(), eq(NOW))).thenReturn(List.of(month));
        var genre = mock(UserReportStatsRepository.CountGroup.class);
        when(genre.getId()).thenReturn(9L);
        when(genre.getName()).thenReturn("문학");
        when(genre.getCount()).thenReturn(3L);
        when(repository.findGenreGroups(20L, ReviewStatus.PUBLISHED)).thenReturn(List.of(genre));
        var report = service.createSnapshot(20L, NOW).orElseThrow().report();
        assertThat(report.readingPattern().monthly()).hasSize(12);
        assertThat(report.readingPattern().monthly().getFirst().month()).isEqualTo("2025-11");
        assertThat(report.readingPattern().monthly().getFirst().count()).isZero();
        assertThat(report.readingPattern().monthly().getLast().count()).isEqualTo(2);
        assertThat(report.favoriteGenres().getFirst().ratio()).isEqualByComparingTo("0.600");
        verify(repository).findRecentKeywords(20L, ReviewStatus.PUBLISHED, NOW.minusMonths(3), NOW,
                PageRequest.of(0, 10));
        verify(repository).findMonthlyReads(20L, OffsetDateTime.parse("2025-11-01T00:00:00+09:00"), NOW);
    }
}
