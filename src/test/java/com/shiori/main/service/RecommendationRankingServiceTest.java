package com.shiori.main.service;

import com.shiori.main.entity.RecommendationStrategy;
import com.shiori.main.repository.RecommendationCandidateRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import com.shiori.book.entity.Book;
import com.shiori.genre.entity.Genre;

import java.math.BigDecimal;
import java.util.Map;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class RecommendationRankingServiceTest {

    @Mock private RecommendationCandidateRepository candidateRepository;
    @Mock private RecommendationProfileService profileService;
    @Mock private RecommendationBookEmotionService bookEmotionService;
    @Mock private EmotionSimilarityCalculator similarityCalculator;
    @Mock private RecommendationScoreCalculator scoreCalculator;
    @Mock private RecommendationStrategyService strategyService;

    @InjectMocks
    private RecommendationRankingService service;

    @Test
    void returnsEmptyWithoutPopularFallbackWhenPreferenceCandidatesAreEmpty() {
        Long userId = 7L;

        when(strategyService.resolve(userId))
                .thenReturn(Optional.of(RecommendationStrategy.PREFERENCE));
        when(candidateRepository.findCandidates(userId, false))
                .thenReturn(List.of());

        RecommendationRankingService.RankingResult result =
                service.rankTop10(userId).orElseThrow();

        assertEquals(RecommendationStrategy.PREFERENCE, result.strategy());
        assertTrue(result.books().isEmpty());

        verify(candidateRepository, never()).findPopularCandidates(userId);
        verifyNoInteractions(
                profileService,
                bookEmotionService,
                similarityCalculator,
                scoreCalculator
        );
    }

    @Test
    void returnsEmptyWithoutPopularFallbackWhenPersonalCandidatesAreEmpty() {
        Long userId = 8L;

        when(strategyService.resolve(userId))
                .thenReturn(Optional.of(RecommendationStrategy.PERSONAL));
        when(candidateRepository.findCandidates(userId, true))
                .thenReturn(List.of());

        RecommendationRankingService.RankingResult result =
                service.rankTop10(userId).orElseThrow();

        assertEquals(RecommendationStrategy.PERSONAL, result.strategy());
        assertTrue(result.books().isEmpty());

        verify(candidateRepository, never()).findPopularCandidates(userId);
        verifyNoInteractions(
                profileService,
                bookEmotionService,
                similarityCalculator,
                scoreCalculator
        );
    }

    @Test
    void skipsRankingWhenPreferencesAreMissing() {
        Long userId = 7L;

        when(strategyService.resolve(userId))
                .thenReturn(Optional.empty());

        assertTrue(service.rankTop10(userId).isEmpty());

        verifyNoInteractions(
                candidateRepository,
                profileService,
                bookEmotionService,
                similarityCalculator,
                scoreCalculator
        );
    }

    @Test
    void includesEvidenceUsedForScoring() {
        Long userId = 7L;
        Book book = mock(Book.class);
        Genre genre = mock(Genre.class);

        Map<Long, Double> userVector = Map.of(1L, 1.0);
        Map<Long, Double> bookVector = Map.of(1L, 0.8);
        BigDecimal score = new BigDecimal("0.8500");

        when(book.getId()).thenReturn(12L);
        when(book.getGenre()).thenReturn(genre);
        when(genre.getId()).thenReturn(9L);
        when(book.getRatingCount()).thenReturn(2);
        when(book.getRatingSum()).thenReturn(16);
        when(book.getReviewCount()).thenReturn(2);

        when(strategyService.resolve(userId))
                .thenReturn(Optional.of(RecommendationStrategy.PREFERENCE));
        when(candidateRepository.findCandidates(userId, false))
                .thenReturn(List.of(book));
        when(profileService.load(userId))
                .thenReturn(
                        new RecommendationProfileService.RecommendationProfile(
                                Set.of(9L),
                                userVector
                        )
                );
        when(bookEmotionService.loadVectors(List.of(book)))
                .thenReturn(Map.of(12L, bookVector));
        when(similarityCalculator.calculate(userVector, bookVector))
                .thenReturn(0.7);
        when(scoreCalculator.calculate(true, 0.7, 8.0, 2, 2))
                .thenReturn(score);

        var result = service.rankTop10(userId).orElseThrow();
        var selected = result.books().getFirst();

        assertThat(result.strategy())
                .isEqualTo(RecommendationStrategy.PREFERENCE);
        assertThat(result.books()).hasSize(1);
        assertThat(selected.book()).isSameAs(book);
        assertThat(selected.score()).isEqualByComparingTo(score);

        assertThat(selected.evidence()).containsExactly(
                "사용자의 선호 설정 또는 읽음 이력에서 반영된 장르와 일치합니다.",
                "사용자 감정 프로필과 도서의 감정 분석 결과 사이에 유사성이 있습니다."
                        + " 다만 이것만으로 유사성이 높다고 단정하지 않습니다.",
                "등록된 평점 2건의 평균은 8점이며, 10점 만점입니다.",
                "등록된 리뷰 수는 2건입니다."
        );

        verify(scoreCalculator).calculate(true, 0.7, 8.0, 2, 2);
    }

    @Test
    void avoidsUnsupportedClaimsWhenEvidenceIsMissing() {
        Long userId = 7L;
        Book book = mock(Book.class);
        Genre genre = mock(Genre.class);

        Map<Long, Double> userVector = Map.of(1L, 1.0);

        when(book.getId()).thenReturn(12L);
        when(book.getGenre()).thenReturn(genre);
        when(genre.getId()).thenReturn(9L);

        when(strategyService.resolve(userId))
                .thenReturn(Optional.of(RecommendationStrategy.PREFERENCE));
        when(candidateRepository.findCandidates(userId, false))
                .thenReturn(List.of(book));
        when(profileService.load(userId))
                .thenReturn(
                        new RecommendationProfileService.RecommendationProfile(
                                Set.of(2L),
                                userVector
                        )
                );
        when(bookEmotionService.loadVectors(List.of(book)))
                .thenReturn(Map.of());
        when(similarityCalculator.calculate(userVector, Map.of()))
                .thenReturn(0.0);
        when(scoreCalculator.calculate(false, 0.0, 0.0, 0, 0))
                .thenReturn(BigDecimal.ZERO);

        var selected = service.rankTop10(userId)
                .orElseThrow()
                .books()
                .getFirst();

        assertThat(selected.evidence()).containsExactly(
                "사용자 취향과 도서의 평점·리뷰 수를 종합하는 추천 계산의 후보입니다."
                        + " 구체적인 취향 일치나 높은 평점은 확인되지 않았습니다."
        );

        verify(scoreCalculator).calculate(false, 0.0, 0.0, 0, 0);
    }
}