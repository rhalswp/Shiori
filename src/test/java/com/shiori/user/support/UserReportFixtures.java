package com.shiori.user.support;

import com.shiori.user.dto.response.UserReportResponse;
import com.shiori.user.service.UserReportSnapshot;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;

public final class UserReportFixtures {

    public static final OffsetDateTime NOW = OffsetDateTime.parse("2026-10-10T10:00:00+09:00");

    private UserReportFixtures() {
    }

    public static UserReportResponse report() {
        return new UserReportResponse(5,
                new UserReportResponse.ReadingPattern(List.of(
                        new UserReportResponse.MonthlyCount("2026-10", 2))),
                List.of(new UserReportResponse.CountItem(2L, "공감", 3)),
                List.of(new UserReportResponse.GenreItem(9L, "문학", 5, new BigDecimal("1.000"))),
                List.of(new UserReportResponse.CountItem(1L, "관계", 2)),
                NOW.minusMonths(3), null, NOW, NOW.plusHours(24));
    }

    public static UserReportSnapshot snapshot() {
        return new UserReportSnapshot(1, report(), List.of(1L, 2L, 3L, 4L, 5L));
    }
}
