package com.shiori.main.service;

import com.shiori.main.entity.UserRecommendation;
import com.shiori.main.repository.RecommendationEmptyCacheRepository;
import com.shiori.main.repository.RecommendationRefreshRepository;
import com.shiori.main.repository.UserRecommendationRepository;
import com.shiori.user.entity.User;
import com.shiori.user.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Pageable;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

import java.time.OffsetDateTime;

import static org.junit.jupiter.api.Assertions.assertSame;

@ExtendWith(MockitoExtension.class)
class RecommendationQueryServiceTest {

    @Mock private UserRepository userRepository;
    @Mock private UserRecommendationRepository recommendationRepository;
    @Mock private RecommendationRefreshService refreshService;
    @Mock private RecommendationEmptyCacheRepository emptyCacheRepository;
    @Mock private RecommendationAsyncRefreshService asyncRefreshService;
    @Mock private RecommendationRefreshRepository refreshRepository;
    @Mock private RecommendationReasonAsyncService reasonAsyncService;

    @InjectMocks
    private RecommendationQueryService service;

    @Test
    void marksEmptyResultAfterRefresh() {
        Long userId = 7L;
        when(userRepository.findByIdAndDeletedAtIsNull(userId))
                .thenReturn(Optional.of(mock(User.class)));
        when(recommendationRepository.findStoredEligibleByUserId(
                eq(userId), any(Pageable.class)
        )).thenReturn(List.of());

        when(refreshRepository.tryAcquire(userId)).thenReturn(Optional.of("token"));

        Optional<UserRecommendation> result =
                service.findHeroRecommendation(userId);

        assertTrue(result.isEmpty());
        verify(refreshService).refresh(userId, "token", Optional.empty());
        verify(emptyCacheRepository).mark(userId);
        verify(refreshRepository).release(userId, "token");
    }

    @Test
    void skipsRefreshWhileEmptyResultIsCached() {
        Long userId = 8L;
        when(userRepository.findByIdAndDeletedAtIsNull(userId))
                .thenReturn(Optional.of(mock(User.class)));
        when(recommendationRepository.findStoredEligibleByUserId(
                eq(userId), any(Pageable.class)
        )).thenReturn(List.of());
        when(emptyCacheRepository.exists(userId)).thenReturn(true);

        Optional<UserRecommendation> result =
                service.findHeroRecommendation(userId);

        assertTrue(result.isEmpty());
        verifyNoInteractions(refreshService);
    }

    @Test
    void returnsValidRecommendationWithoutRefreshing() {
        Long userId = 7L;
        UserRecommendation recommendation =
                stubCachedRecommendation(
                        userId,
                        OffsetDateTime.now().plusDays(1)
                );

        when(refreshRepository.findRefreshVersion(userId))
                .thenReturn(Optional.empty());

        Optional<UserRecommendation> result =
                service.findHeroRecommendation(userId);

        assertSame(recommendation, result.orElseThrow());
        verify(emptyCacheRepository).clear(userId);
        verifyNoInteractions(refreshService, asyncRefreshService);
    }

    @Test
    void returnsExpiredRecommendationAndRequestsAsyncRefresh() {
        Long userId = 7L;
        UserRecommendation recommendation =
                stubCachedRecommendation(
                        userId,
                        OffsetDateTime.now().minusDays(1)
                );

        when(refreshRepository.findRefreshVersion(userId))
                .thenReturn(Optional.empty());

        Optional<UserRecommendation> result =
                service.findHeroRecommendation(userId);

        assertSame(recommendation, result.orElseThrow());
        verify(asyncRefreshService).requestRefresh(userId);
        verifyNoInteractions(refreshService);
    }

    @Test
    void requestsAsyncRefreshWhenPreferencesChangedBeforeExpiry() {
        Long userId = 7L;
        UserRecommendation recommendation =
                stubCachedRecommendation(
                        userId,
                        OffsetDateTime.now().plusDays(1)
                );

        when(refreshRepository.findRefreshVersion(userId))
                .thenReturn(Optional.of("changed-version"));

        Optional<UserRecommendation> result =
                service.findHeroRecommendation(userId);

        assertSame(recommendation, result.orElseThrow());
        verify(asyncRefreshService).requestRefresh(userId);
        verifyNoInteractions(refreshService);
    }

    @Test
    void returnsCachedRecommendationWhenRefreshStateReadFails() {
        Long userId = 7L;
        UserRecommendation recommendation = stubCachedRecommendation(
                userId, OffsetDateTime.now().plusDays(1)
        );
        when(refreshRepository.findRefreshVersion(userId))
                .thenThrow(new IllegalStateException("Redis unavailable"));

        assertSame(recommendation,
                service.findHeroRecommendation(userId).orElseThrow());
        verifyNoInteractions(refreshService, asyncRefreshService);
    }

    @Test
    void returnsCachedRecommendationWhenEmptyCacheCleanupFails() {
        Long userId = 7L;
        UserRecommendation recommendation = stubCachedRecommendation(
                userId, OffsetDateTime.now().plusDays(1)
        );
        doThrow(new IllegalStateException("Redis unavailable"))
                .when(emptyCacheRepository).clear(userId);

        assertSame(recommendation,
                service.findHeroRecommendation(userId).orElseThrow());
        verifyNoInteractions(refreshService, asyncRefreshService);
    }

    @Test
    void returnsExpiredRecommendationWhenAsyncRequestFails() {
        Long userId = 7L;
        UserRecommendation recommendation = stubCachedRecommendation(
                userId, OffsetDateTime.now().minusDays(1)
        );
        doThrow(new IllegalStateException("Redis unavailable"))
                .when(asyncRefreshService).requestRefresh(userId);

        assertSame(recommendation,
                service.findHeroRecommendation(userId).orElseThrow());
        verifyNoInteractions(refreshService);
    }

    @Test
    void doesNotGenerateWhenInitialLockIsOwnedByAnotherRequest() {
        Long userId = 7L;
        stubMissingRecommendation(userId);
        when(refreshRepository.tryAcquire(userId)).thenReturn(Optional.empty());

        assertTrue(service.findHeroRecommendation(userId).isEmpty());
        verifyNoInteractions(refreshService);
        verify(refreshRepository, never()).release(eq(userId), anyString());
    }

    @Test
    void doesNotGenerateWithoutLockWhenRedisFails() {
        Long userId = 7L;
        stubMissingRecommendation(userId);
        when(refreshRepository.tryAcquire(userId))
                .thenThrow(new IllegalStateException("Redis unavailable"));

        assertTrue(assertDoesNotThrow(
                () -> service.findHeroRecommendation(userId)
        ).isEmpty());
        verifyNoInteractions(refreshService);
    }

    @Test
    void rechecksStoredRecommendationAfterAcquiringLock() {
        Long userId = 7L;
        UserRecommendation recommendation = mock(UserRecommendation.class);
        when(userRepository.findByIdAndDeletedAtIsNull(userId))
                .thenReturn(Optional.of(mock(User.class)));
        when(recommendationRepository.findStoredEligibleByUserId(
                eq(userId), any(Pageable.class)
        )).thenReturn(List.of(), List.of(recommendation));
        when(refreshRepository.tryAcquire(userId)).thenReturn(Optional.of("token"));

        assertSame(recommendation,
                service.findHeroRecommendation(userId).orElseThrow());
        verifyNoInteractions(refreshService);
        verify(refreshRepository).release(userId, "token");
    }

    @Test
    void clearsProcessedVersionAfterInitialGeneration() {
        Long userId = 7L;
        UserRecommendation recommendation = mock(UserRecommendation.class);
        when(userRepository.findByIdAndDeletedAtIsNull(userId))
                .thenReturn(Optional.of(mock(User.class)));
        when(recommendationRepository.findStoredEligibleByUserId(
                eq(userId), any(Pageable.class)
        )).thenReturn(List.of(), List.of(), List.of(recommendation));
        when(refreshRepository.tryAcquire(userId)).thenReturn(Optional.of("token"));
        when(refreshRepository.findRefreshVersion(userId))
                .thenReturn(Optional.of("version-1"));
        when(refreshRepository.clearIfUnchanged(userId, "version-1"))
                .thenReturn(true);

        assertSame(recommendation,
                service.findHeroRecommendation(userId).orElseThrow());
        verify(refreshService).refresh(userId, "token", Optional.of("version-1"));
        verify(refreshRepository).clearIfUnchanged(userId, "version-1");
        verify(refreshRepository).release(userId, "token");
        verifyNoInteractions(asyncRefreshService);
    }

    @Test
    void doesNotCacheEmptyResultWhenNewChangeRemains() {
        Long userId = 7L;
        stubMissingRecommendation(userId);
        when(refreshRepository.tryAcquire(userId)).thenReturn(Optional.of("token"));
        when(refreshRepository.findRefreshVersion(userId))
                .thenReturn(Optional.of("version-1"));
        when(refreshRepository.clearIfUnchanged(userId, "version-1"))
                .thenReturn(false);

        assertTrue(service.findHeroRecommendation(userId).isEmpty());
        verify(refreshService).refresh(userId, "token", Optional.of("version-1"));
        verify(emptyCacheRepository, never()).mark(userId);
        verify(emptyCacheRepository).clear(userId);
        verify(refreshRepository).release(userId, "token");
    }

    @Test
    void retainsMarkerAndReleasesLockWhenInitialGenerationFails() {
        Long userId = 7L;
        stubMissingRecommendation(userId);
        when(refreshRepository.tryAcquire(userId)).thenReturn(Optional.of("token"));
        when(refreshRepository.findRefreshVersion(userId))
                .thenReturn(Optional.of("version-1"));
        doThrow(new IllegalStateException("version changed"))
                .when(refreshService)
                .refresh(userId, "token", Optional.of("version-1"));

        assertTrue(service.findHeroRecommendation(userId).isEmpty());
        verify(refreshRepository, never()).clearIfUnchanged(eq(userId), anyString());
        verify(emptyCacheRepository, never()).mark(userId);
        verify(refreshRepository).release(userId, "token");
    }

    @Test
    void returnsCreatedRecommendationWhenCleanupFails() {
        Long userId = 7L;
        UserRecommendation recommendation = mock(UserRecommendation.class);
        when(userRepository.findByIdAndDeletedAtIsNull(userId))
                .thenReturn(Optional.of(mock(User.class)));
        when(recommendationRepository.findStoredEligibleByUserId(
                eq(userId), any(Pageable.class)
        )).thenReturn(List.of(), List.of(), List.of(recommendation));
        when(refreshRepository.tryAcquire(userId)).thenReturn(Optional.of("token"));
        when(refreshRepository.findRefreshVersion(userId))
                .thenReturn(Optional.of("version-1"));
        when(refreshRepository.clearIfUnchanged(userId, "version-1"))
                .thenThrow(new IllegalStateException("Redis unavailable"));
        doThrow(new IllegalStateException("Redis unavailable"))
                .when(refreshRepository).release(userId, "token");

        assertSame(recommendation,
                service.findHeroRecommendation(userId).orElseThrow());
        verify(refreshRepository).release(userId, "token");
    }

    @Test
    void bypassesEmptyCacheWhenPreferenceChangeIsPending() {
        Long userId = 7L;
        stubMissingRecommendation(userId);
        when(emptyCacheRepository.exists(userId)).thenReturn(true);
        when(refreshRepository.findRefreshVersion(userId))
                .thenReturn(Optional.of("version-1"));
        when(refreshRepository.tryAcquire(userId)).thenReturn(Optional.of("token"));
        when(refreshRepository.clearIfUnchanged(userId, "version-1"))
                .thenReturn(true);

        assertTrue(service.findHeroRecommendation(userId).isEmpty());
        verify(refreshService).refresh(userId, "token", Optional.of("version-1"));
        verify(refreshRepository).clearIfUnchanged(userId, "version-1");
        verify(refreshRepository).release(userId, "token");
    }

    private void stubMissingRecommendation(Long userId) {
        when(userRepository.findByIdAndDeletedAtIsNull(userId))
                .thenReturn(Optional.of(mock(User.class)));
        when(recommendationRepository.findStoredEligibleByUserId(
                eq(userId), any(Pageable.class)
        )).thenReturn(List.of());
    }

    private UserRecommendation stubCachedRecommendation(
            Long userId,
            OffsetDateTime expiresAt
    ) {
        UserRecommendation recommendation = mock(UserRecommendation.class);

        when(userRepository.findByIdAndDeletedAtIsNull(userId))
                .thenReturn(Optional.of(mock(User.class)));
        when(recommendationRepository.findStoredEligibleByUserId(
                eq(userId), any(Pageable.class)
        )).thenReturn(List.of(recommendation));
        when(recommendation.getExpiresAt()).thenReturn(expiresAt);

        return recommendation;
    }

    @Test
    void requestsReasonAfterSuccessfulInitialGeneration() {
        var target = stubInitialReasonTarget(true);

        assertTrue(service.findHeroRecommendation(7L).isPresent());

        verify(reasonAsyncService).requestGeneration(target);
        verifyNoMoreInteractions(reasonAsyncService);
    }

    @Test
    void doesNotRequestReasonWhenNewChangeRemainsAfterInitialGeneration() {
        stubInitialReasonTarget(false);

        assertTrue(service.findHeroRecommendation(7L).isPresent());

        verifyNoInteractions(reasonAsyncService);
    }

    private RecommendationRefreshService.ReasonTarget stubInitialReasonTarget(
            boolean versionCleared
    ) {
        Long userId = 7L;
        UserRecommendation recommendation = mock(UserRecommendation.class);

        var target = new RecommendationRefreshService.ReasonTarget(
                userId,
                12L,
                "데미안",
                "헤르만 헤세",
                OffsetDateTime.parse("2026-10-09T00:00:00Z"),
                List.of("사용자 장르 프로필과 일치합니다.")
        );

        when(userRepository.findByIdAndDeletedAtIsNull(userId))
                .thenReturn(Optional.of(mock(User.class)));

        when(recommendationRepository.findStoredEligibleByUserId(
                eq(userId),
                any(Pageable.class)
        )).thenReturn(
                List.of(),
                List.of(),
                List.of(recommendation)
        );

        when(refreshRepository.tryAcquire(userId))
                .thenReturn(Optional.of("token"));
        when(refreshRepository.findRefreshVersion(userId))
                .thenReturn(Optional.of("version-1"));
        when(refreshRepository.clearIfUnchanged(userId, "version-1"))
                .thenReturn(versionCleared);
        when(refreshService.refresh(
                userId,
                "token",
                Optional.of("version-1")
        )).thenReturn(Optional.of(target));

        return target;
    }
}
