package com.shiori.review.service;

import com.shiori.global.exception.BusinessException;
import com.shiori.global.exception.ErrorCode;
import com.shiori.review.entity.Review;
import com.shiori.review.entity.ReviewStatus;
import com.shiori.review.repository.ReviewRepository;
import com.shiori.user.entity.User;
import com.shiori.user.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.OffsetDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class DraftServiceTest {

    private UserRepository userRepository;
    private ReviewRepository reviewRepository;
    private DraftService draftService;

    @BeforeEach
    void setUp() {
        userRepository = mock(UserRepository.class);
        reviewRepository = mock(ReviewRepository.class);
        draftService = new DraftService(userRepository, reviewRepository);
    }

    @Test
    void createsDraftForActiveUser() {
        User user = mock(User.class);
        when(userRepository.findById(7L)).thenReturn(Optional.of(user));
        when(reviewRepository.save(any(Review.class))).thenAnswer(invocation -> {
            Review draft = invocation.getArgument(0);
            assertEquals(ReviewStatus.DRAFT, draft.getStatus());
            assertEquals(user, draft.getUser());
            // 저장 결과의 ID를 반환해 서비스의 반환값까지 확인한다.
            Review saved = mock(Review.class);
            when(saved.getId()).thenReturn(12L);
            return saved;
        });

        assertEquals(12L, draftService.create(7L));
    }

    @Test
    void rejectsDeletedUser() {
        User user = mock(User.class);
        when(user.getDeletedAt()).thenReturn(OffsetDateTime.now());
        when(userRepository.findById(7L)).thenReturn(Optional.of(user));

        BusinessException exception = assertThrows(BusinessException.class,
                () -> draftService.create(7L));

        assertEquals(ErrorCode.UNAUTHORIZED, exception.getErrorCode());
        verifyNoInteractions(reviewRepository);
    }
}
