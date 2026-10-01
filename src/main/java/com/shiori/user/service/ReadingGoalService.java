package com.shiori.user.service;

import com.shiori.book.entity.ShelfStatus;
import com.shiori.book.repository.UserBookRepository;
import com.shiori.global.exception.BusinessException;
import com.shiori.global.exception.ErrorCode;
import com.shiori.user.dto.response.ReadingGoalResponse;
import com.shiori.user.entity.User;
import com.shiori.user.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.time.YearMonth;
import java.time.ZoneId;

@Service
@Transactional(readOnly = true)
public class ReadingGoalService {

    private static final ZoneId SERVICE_ZONE =
            ZoneId.of("Asia/Seoul");

    private final UserRepository userRepository;
    private final UserBookRepository userBookRepository;

    public ReadingGoalService(
            UserRepository userRepository,
            UserBookRepository userBookRepository
    ) {
        this.userRepository = userRepository;
        this.userBookRepository = userBookRepository;
    }

    public ReadingGoalResponse getGoal(Long userId) {
        User user = userRepository
                .findByIdAndDeletedAtIsNull(userId)
                .orElseThrow(
                        () -> new BusinessException(
                                ErrorCode.USER_NOT_FOUND
                        )
                );

        YearMonth currentMonth = YearMonth.now(SERVICE_ZONE);

        OffsetDateTime startAt = currentMonth
                .atDay(1)
                .atStartOfDay(SERVICE_ZONE)
                .toOffsetDateTime();

        OffsetDateTime endAt = currentMonth
                .plusMonths(1)
                .atDay(1)
                .atStartOfDay(SERVICE_ZONE)
                .toOffsetDateTime();

        long readCount = userBookRepository.countMonthlyReads(
                userId,
                ShelfStatus.READ,
                startAt,
                endAt
        );

        int monthlyGoal = user.getMonthlyGoal();

        double progress =
                readCount / (double) monthlyGoal;

        return new ReadingGoalResponse(
                monthlyGoal,
                readCount,
                progress
        );
    }
}