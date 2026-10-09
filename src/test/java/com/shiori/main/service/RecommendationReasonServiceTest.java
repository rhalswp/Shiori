package com.shiori.main.service;

import com.shiori.book.entity.Book;
import com.shiori.main.entity.RecommendationStrategy;
import com.shiori.main.entity.UserRecommendation;
import com.shiori.main.repository.RecommendationRefreshRepository;
import com.shiori.main.repository.UserRecommendationRepository;
import com.shiori.user.entity.User;
import com.shiori.user.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageRequest;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class RecommendationReasonServiceTest {

    private static final Long USER_ID = 7L;
    private static final Long BOOK_ID = 12L;
    private static final String REASON =
            "선호하시는 장르와 연결되는 도서예요.";

    @Mock
    private UserRepository userRepository;

    @Mock
    private UserRecommendationRepository recommendationRepository;

    @Mock
    private RecommendationRefreshRepository refreshRepository;

    private RecommendationReasonService service;
    private OffsetDateTime generatedAt;

    @BeforeEach
    void setUp() {
        service = new RecommendationReasonService(
                userRepository,
                recommendationRepository,
                refreshRepository
        );

        generatedAt = OffsetDateTime.now(ZoneOffset.UTC)
                .minusHours(1)
                .truncatedTo(ChronoUnit.MICROS);
    }

    @Test
    void updatesMatchingRecommendationWithoutExtendingExpiry() {
        UserRecommendation current =
                stubCurrent(BOOK_ID, generatedAt);
        OffsetDateTime originalExpiry = current.getExpiresAt();

        assertThat(service.updateReason(target(generatedAt), REASON))
                .isTrue();

        assertThat(current.getReason()).isEqualTo(REASON);
        assertThat(current.getGeneratedAt()).isEqualTo(generatedAt);
        assertThat(current.getExpiresAt()).isEqualTo(originalExpiry);
    }

    @Test
    void rejectsResultForDifferentBook() {
        UserRecommendation current = stubCurrent(99L, generatedAt);

        assertThat(service.updateReason(target(generatedAt), REASON))
                .isFalse();

        assertThat(current.getReason())
                .isEqualTo(UserRecommendation.DEFAULT_REASON);
    }

    @Test
    void rejectsResultForReplacedRecommendationOfSameBook() {
        UserRecommendation current =
                stubCurrent(BOOK_ID, generatedAt.plusMinutes(1));

        assertThat(service.updateReason(target(generatedAt), REASON))
                .isFalse();

        assertThat(current.getReason())
                .isEqualTo(UserRecommendation.DEFAULT_REASON);
    }

    @Test
    void rejectsExpiredRecommendation() {
        OffsetDateTime expiredGeneration = generatedAt.minusDays(8);
        UserRecommendation current =
                stubCurrent(BOOK_ID, expiredGeneration);

        assertThat(service.updateReason(
                target(expiredGeneration),
                REASON
        )).isFalse();

        assertThat(current.getReason())
                .isEqualTo(UserRecommendation.DEFAULT_REASON);
    }

    @Test
    void doesNotOverwritePreviouslyGeneratedReason() {
        UserRecommendation current =
                stubCurrent(BOOK_ID, generatedAt);
        current.updateReason("이미 저장된 추천 문구예요.");

        assertThat(service.updateReason(target(generatedAt), REASON))
                .isFalse();

        assertThat(current.getReason())
                .isEqualTo("이미 저장된 추천 문구예요.");
    }

    @Test
    void skipsDefaultOrMissingReasonBeforeAccessingRepositories() {
        var target = target(generatedAt);

        assertThat(service.updateReason(target, null)).isFalse();
        assertThat(service.updateReason(target, " ")).isFalse();
        assertThat(service.updateReason(
                target,
                UserRecommendation.DEFAULT_REASON
        )).isFalse();

        verifyNoInteractions(
                userRepository,
                recommendationRepository,
                refreshRepository
        );
    }

    @Test
    void rejectsResultWhenRefreshIsRequested() {
        when(userRepository.findByIdForUpdate(USER_ID))
                .thenReturn(Optional.of(mock(User.class)));
        when(refreshRepository.findRefreshVersion(USER_ID))
                .thenReturn(Optional.of("new-version"));

        assertThat(service.updateReason(target(generatedAt), REASON))
                .isFalse();

        verifyNoInteractions(recommendationRepository);
    }

    private UserRecommendation stubCurrent(
            Long bookId,
            OffsetDateTime currentGeneratedAt
    ) {
        User user = mock(User.class);
        Book book = mock(Book.class);
        when(book.getId()).thenReturn(bookId);

        UserRecommendation current = UserRecommendation.create(
                user,
                book,
                new BigDecimal("0.8500"),
                RecommendationStrategy.PREFERENCE,
                currentGeneratedAt
        );

        when(userRepository.findByIdForUpdate(USER_ID))
                .thenReturn(Optional.of(user));
        when(recommendationRepository.findStoredEligibleByUserId(
                USER_ID,
                PageRequest.of(0, 1)
        )).thenReturn(List.of(current));

        return current;
    }

    private RecommendationRefreshService.ReasonTarget target(
            OffsetDateTime targetGeneratedAt
    ) {
        return new RecommendationRefreshService.ReasonTarget(
                USER_ID,
                BOOK_ID,
                "데미안",
                "헤르만 헤세",
                targetGeneratedAt,
                List.of("사용자 장르 프로필과 일치합니다.")
        );
    }

    @Test
    void allowsGenerationForCurrentRecommendationWithDefaultReason() {
        stubGenerationCandidate(BOOK_ID, generatedAt);

        assertThat(service.isGenerationNeeded(target(generatedAt))).isTrue();

        verify(userRepository, never()).findByIdForUpdate(anyLong());
    }

    @Test
    void rejectsGenerationForReplacedRecommendation() {
        stubGenerationCandidate(BOOK_ID, generatedAt.plusMinutes(1));

        assertThat(service.isGenerationNeeded(target(generatedAt))).isFalse();
    }

    @Test
    void rejectsGenerationForExpiredRecommendation() {
        OffsetDateTime expiredGeneration = generatedAt.minusDays(8);
        stubGenerationCandidate(BOOK_ID, expiredGeneration);

        assertThat(service.isGenerationNeeded(target(expiredGeneration))).isFalse();
    }

    @Test
    void rejectsGenerationWhenReasonIsAlreadySupplemented() {
        UserRecommendation current =
                stubGenerationCandidate(BOOK_ID, generatedAt);
        current.updateReason("이미 저장된 추천 문구예요.");

        assertThat(service.isGenerationNeeded(target(generatedAt))).isFalse();
    }

    @Test
    void rejectsGenerationWhenRefreshMarkerExists() {
        when(userRepository.findByIdAndDeletedAtIsNull(USER_ID))
                .thenReturn(Optional.of(mock(User.class)));
        when(refreshRepository.findRefreshVersion(USER_ID))
                .thenReturn(Optional.of("new-version"));

        assertThat(service.isGenerationNeeded(target(generatedAt))).isFalse();

        verifyNoInteractions(recommendationRepository);
    }

    @Test
    void rejectsGenerationForMissingUser() {
        when(userRepository.findByIdAndDeletedAtIsNull(USER_ID))
                .thenReturn(Optional.empty());

        assertThat(service.isGenerationNeeded(target(generatedAt))).isFalse();

        verifyNoInteractions(
                refreshRepository,
                recommendationRepository
        );
    }

    private UserRecommendation stubGenerationCandidate(
            Long bookId,
            OffsetDateTime currentGeneratedAt
    ) {
        User user = mock(User.class);
        Book book = mock(Book.class);
        when(book.getId()).thenReturn(bookId);

        UserRecommendation current = UserRecommendation.create(
                user,
                book,
                new BigDecimal("0.8500"),
                RecommendationStrategy.PREFERENCE,
                currentGeneratedAt
        );

        when(userRepository.findByIdAndDeletedAtIsNull(USER_ID))
                .thenReturn(Optional.of(user));
        when(recommendationRepository.findStoredEligibleByUserId(
                USER_ID,
                PageRequest.of(0, 1)
        )).thenReturn(List.of(current));

        return current;
    }
}