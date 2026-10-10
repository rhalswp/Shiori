package com.shiori.user.service;

import com.shiori.review.entity.ReviewStatus;
import com.shiori.user.dto.response.UserReportResponse;
import com.shiori.user.dto.response.UserReportResponse.*;
import com.shiori.user.repository.UserReportStatsRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Propagation;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.OffsetDateTime;
import java.time.YearMonth;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.IntStream;

@Service
@RequiredArgsConstructor
public class UserReportStatsService {

    private final UserReportStatsRepository repository;

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ,
            propagation = Propagation.REQUIRES_NEW)
    public Optional<UserReportSnapshot> createSnapshot(Long userId, OffsetDateTime now) {
        List<Long> reviewIds = repository.findPublishedReviewIds(userId, ReviewStatus.PUBLISHED);
        if (reviewIds.size() < 5) {
            return Optional.empty();
        }
        YearMonth first = YearMonth.from(now).minusMonths(11);
        OffsetDateTime from = first.atDay(1).atStartOfDay()
                .atZone(java.time.ZoneId.of("Asia/Seoul")).toOffsetDateTime();
        Map<String, Long> reads = new HashMap<>();
        repository.findMonthlyReads(userId, from, now)
                .forEach(row -> reads.put(row.getMonth(), row.getCount()));
        List<MonthlyCount> monthly = IntStream.range(0, 12)
                .mapToObj(index -> first.plusMonths(index).toString())
                .map(month -> new MonthlyCount(month, reads.getOrDefault(month, 0L))).toList();
        List<CountItem> emotions = repository.findEmotionGroups(userId, ReviewStatus.PUBLISHED)
                .stream().map(this::toCountItem).toList();
        List<GenreItem> genres = repository.findGenreGroups(userId, ReviewStatus.PUBLISHED)
                .stream().map(row -> new GenreItem(row.getId(), row.getName(), row.getCount(),
                        BigDecimal.valueOf(row.getCount()).divide(BigDecimal.valueOf(reviewIds.size()),
                                3, RoundingMode.HALF_UP))).toList();
        OffsetDateTime keywordFrom = now.minusMonths(3);
        List<CountItem> keywords = repository.findRecentKeywords(userId, ReviewStatus.PUBLISHED,
                        keywordFrom, now, PageRequest.of(0, 10))
                .stream().map(this::toCountItem).toList();
        UserReportResponse report = new UserReportResponse(reviewIds.size(), new ReadingPattern(monthly),
                emotions, genres, keywords, keywordFrom, null, now, now.plusHours(24));
        return Optional.of(new UserReportSnapshot(1, report, reviewIds));
    }

    private CountItem toCountItem(UserReportStatsRepository.CountGroup row) {
        return new CountItem(row.getId(), row.getName(), row.getCount());
    }
}
