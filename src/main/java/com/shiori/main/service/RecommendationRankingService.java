package com.shiori.main.service;

import com.shiori.book.entity.Book;
import com.shiori.main.entity.RecommendationStrategy;
import com.shiori.main.repository.RecommendationCandidateRepository;
import com.shiori.main.service.RecommendationProfileService.RecommendationProfile;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class RecommendationRankingService {

    private final RecommendationCandidateRepository candidateRepository;
    private final RecommendationProfileService profileService;
    private final RecommendationBookEmotionService bookEmotionService;
    private final EmotionSimilarityCalculator similarityCalculator;
    private final RecommendationScoreCalculator scoreCalculator;
    private final RecommendationStrategyService strategyService;

    public RankingResult rankTop10(Long userId) {
        RecommendationStrategy strategy = strategyService.resolve(userId);
        boolean includeHistory = strategy == RecommendationStrategy.PERSONAL;

        List<Book> candidates = strategy == RecommendationStrategy.POPULAR
                ? candidateRepository.findPopularCandidates(userId)
                : candidateRepository.findCandidates(userId, includeHistory);

        if (candidates.isEmpty()
                && strategy != RecommendationStrategy.POPULAR) {
            candidates = candidateRepository.findPopularCandidates(userId);
            strategy = RecommendationStrategy.POPULAR;
        }

        if (candidates.isEmpty()) {
            return new RankingResult(strategy, List.of());
        }

        RecommendationProfile profile = strategy == RecommendationStrategy.POPULAR
                ? new RecommendationProfile(Set.of(), Map.of())
                : profileService.load(userId);

        Map<Long, Map<Long, Double>> bookVectors =
                bookEmotionService.loadVectors(candidates);

        int maxReviewCount = candidates.stream()
                .mapToInt(Book::getReviewCount)
                .max()
                .orElse(0);

        List<ScoredBook> ranked = candidates.stream()
                .map(book -> scoreBook(
                        book, profile, bookVectors, maxReviewCount
                ))
                .sorted(
                        Comparator.comparing(ScoredBook::score)
                                .reversed()
                                .thenComparing(item -> item.book().getId())
                )
                .limit(10)
                .toList();

        return new RankingResult(strategy, ranked);
    }

    private ScoredBook scoreBook(
            Book book,
            RecommendationProfile profile,
            Map<Long, Map<Long, Double>> bookVectors,
            int maxReviewCount
    ) {
        double similarity = similarityCalculator.calculate(
                profile.emotionVector(),
                bookVectors.getOrDefault(book.getId(), Map.of())
        );

        double averageRating = book.getRatingCount() == 0
                ? 0.0
                : (double) book.getRatingSum() / book.getRatingCount();

        BigDecimal score = scoreCalculator.calculate(
                profile.genreIds().contains(book.getGenre().getId()),
                similarity,
                averageRating,
                book.getReviewCount(),
                maxReviewCount
        );

        return new ScoredBook(book, score);
    }

    public record RankingResult(
            RecommendationStrategy strategy,
            List<ScoredBook> books
    ) {
    }
    public record ScoredBook(Book book, BigDecimal score) {
    }
}
