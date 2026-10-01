package com.shiori.user.service;

import com.shiori.book.entity.ShelfStatus;
import com.shiori.book.repository.UserBookRepository;
import com.shiori.global.exception.BusinessException;
import com.shiori.user.dto.response.ReadingGoalResponse;
import com.shiori.user.entity.Gender;
import com.shiori.user.entity.User;
import com.shiori.user.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.OffsetDateTime;
import java.time.YearMonth;
import java.time.ZoneId;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ReadingGoalServiceTest {

    private static final Long USER_ID = 1L;
    private static final ZoneId SERVICE_ZONE =
            ZoneId.of("Asia/Seoul");

    @Mock
    private UserRepository userRepository;

    @Mock
    private UserBookRepository userBookRepository;

    private ReadingGoalService readingGoalService;

    @BeforeEach
    void setUp() {
        readingGoalService = new ReadingGoalService(
                userRepository,
                userBookRepository
        );
    }

    @Test
    void returnsReadingGoal() {
        User user = User.createLocal(
                "reader@example.com",
                "encoded-password",
                "reader",
                (short) 2000,
                Gender.NONE,
                5
        );

        YearMonth currentMonth =
                YearMonth.now(SERVICE_ZONE);

        OffsetDateTime startAt = currentMonth
                .atDay(1)
                .atStartOfDay(SERVICE_ZONE)
                .toOffsetDateTime();

        OffsetDateTime endAt = currentMonth
                .plusMonths(1)
                .atDay(1)
                .atStartOfDay(SERVICE_ZONE)
                .toOffsetDateTime();

        when(userRepository.findByIdAndDeletedAtIsNull(USER_ID))
                .thenReturn(Optional.of(user));

        when(userBookRepository.countMonthlyReads(
                eq(USER_ID),
                eq(ShelfStatus.READ),
                eq(startAt),
                eq(endAt)
        )).thenReturn(3L);

        ReadingGoalResponse response =
                readingGoalService.getGoal(USER_ID);

        assertEquals(5, response.monthlyGoal());
        assertEquals(3L, response.readCount());
        assertEquals(0.6, response.progress());

        verify(userBookRepository).countMonthlyReads(
                USER_ID,
                ShelfStatus.READ,
                startAt,
                endAt
        );
    }

    @Test
    void rejectsMissingUser() {
        when(userRepository.findByIdAndDeletedAtIsNull(USER_ID))
                .thenReturn(Optional.empty());

        assertThrows(
                BusinessException.class,
                () -> readingGoalService.getGoal(USER_ID)
        );
    }
}