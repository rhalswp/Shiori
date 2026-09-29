package com.shiori.main.service;

import com.shiori.book.entity.Book;
import com.shiori.genre.entity.Genre;
import com.shiori.main.entity.RecommendationStrategy;
import com.shiori.main.repository.RecommendationCandidateRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyDouble;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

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
    void usesPopularFallbackWhenPreferenceCandidatesAreEmpty() {
        Long userId = 7L;
        Book book = mock(Book.class);
        Genre genre = mock(Genre.class);

        when(strategyService.resolve(userId))
                .thenReturn(RecommendationStrategy.PREFERENCE);
        when(candidateRepository.findCandidates(userId, false))
                .thenReturn(List.of());
        when(candidateRepository.findPopularCandidates(userId))
                .thenReturn(List.of(book));
        when(book.getId()).thenReturn(10L);
        when(book.getGenre()).thenReturn(genre);
        when(genre.getId()).thenReturn(2L);
        when(bookEmotionService.loadVectors(List.of(book)))
                .thenReturn(Map.of());
        when(scoreCalculator.calculate(
                anyBoolean(), anyDouble(), anyDouble(), anyInt(), anyInt()
        )).thenReturn(new BigDecimal("0.1000"));

        RecommendationRankingService.RankingResult result =
                service.rankTop10(userId);

        assertEquals(RecommendationStrategy.POPULAR, result.strategy());
        assertEquals(10L, result.books().getFirst().book().getId());
        verifyNoInteractions(profileService);
    }

    @Test
    void returnsEmptyWhenNoPopularBooksExist() {
        Long userId = 8L;

        when(strategyService.resolve(userId))
                .thenReturn(RecommendationStrategy.POPULAR);
        when(candidateRepository.findPopularCandidates(userId))
                .thenReturn(List.of());

        RecommendationRankingService.RankingResult result =
                service.rankTop10(userId);

        assertEquals(RecommendationStrategy.POPULAR, result.strategy());
        assertTrue(result.books().isEmpty());
        verifyNoInteractions(profileService, bookEmotionService);
    }
}