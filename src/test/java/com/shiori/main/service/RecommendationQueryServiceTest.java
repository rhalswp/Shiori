package com.shiori.main.service;

import com.shiori.main.entity.UserRecommendation;
import com.shiori.main.repository.RecommendationEmptyCacheRepository;
import com.shiori.main.repository.UserRecommendationRepository;
import com.shiori.user.entity.User;
import com.shiori.user.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Pageable;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RecommendationQueryServiceTest {

    @Mock private UserRepository userRepository;
    @Mock private UserRecommendationRepository recommendationRepository;
    @Mock private RecommendationRefreshService refreshService;
    @Mock private RecommendationEmptyCacheRepository emptyCacheRepository;

    @InjectMocks
    private RecommendationQueryService service;

    @Test
    void marksEmptyResultAfterRefresh() {
        Long userId = 7L;
        when(userRepository.findByIdAndDeletedAtIsNull(userId))
                .thenReturn(Optional.of(mock(User.class)));
        when(recommendationRepository.findActiveByUserId(
                eq(userId), any(OffsetDateTime.class), any(Pageable.class)
        )).thenReturn(List.of());

        Optional<UserRecommendation> result =
                service.findHeroRecommendation(userId);

        assertTrue(result.isEmpty());
        verify(refreshService).refresh(userId);
        verify(emptyCacheRepository).mark(userId);
    }

    @Test
    void skipsRefreshWhileEmptyResultIsCached() {
        Long userId = 8L;
        when(userRepository.findByIdAndDeletedAtIsNull(userId))
                .thenReturn(Optional.of(mock(User.class)));
        when(recommendationRepository.findActiveByUserId(
                eq(userId), any(OffsetDateTime.class), any(Pageable.class)
        )).thenReturn(List.of());
        when(emptyCacheRepository.exists(userId)).thenReturn(true);

        Optional<UserRecommendation> result =
                service.findHeroRecommendation(userId);

        assertTrue(result.isEmpty());
        verifyNoInteractions(refreshService);
    }
}