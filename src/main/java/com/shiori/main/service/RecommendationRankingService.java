package com.shiori.main.service;

import com.shiori.book.entity.Book;
import com.shiori.main.entity.RecommendationStrategy;
import com.shiori.main.repository.RecommendationCandidateRepository;
import com.shiori.main.service.RecommendationProfileService.RecommendationProfile;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.ArrayList;

import java.math.BigDecimal;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

import java.util.Optional;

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

    public Optional<RankingResult> rankTop10(Long userId) {
        Optional<RecommendationStrategy> resolved =
                strategyService.resolve(userId);

        if (resolved.isEmpty()) {
            return Optional.empty();
        }

        RecommendationStrategy strategy = resolved.get();
        boolean includeHistory = strategy == RecommendationStrategy.PERSONAL;

        List<Book> candidates =
                candidateRepository.findCandidates(userId, includeHistory);

        if (candidates.isEmpty()) {
            return Optional.of(new RankingResult(strategy, List.of()));
        }

        RecommendationProfile profile = profileService.load(userId);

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

        return Optional.of(new RankingResult(strategy, ranked));
    }

    private ScoredBook scoreBook(
            Book book,
            RecommendationProfile profile,
            Map<Long, Map<Long, Double>> bookVectors,
            int maxReviewCount
    ) {
        boolean genreMatches =
                profile.genreIds().contains(book.getGenre().getId());

        double similarity = similarityCalculator.calculate(
                profile.emotionVector(),
                bookVectors.getOrDefault(book.getId(), Map.of())
        );

        double averageRating = book.getRatingCount() == 0
                ? 0.0
                : (double) book.getRatingSum() / book.getRatingCount();

        BigDecimal score = scoreCalculator.calculate(
                genreMatches,
                similarity,
                averageRating,
                book.getReviewCount(),
                maxReviewCount
        );

        List<String> evidence = new ArrayList<>();

        // 장르 프로필에는 선호 설정과 읽음 이력이 함께 포함될 수 있음
        if (genreMatches) {
            evidence.add(
                    "사용자의 선호 설정 또는 읽음 이력에서 반영된 장르와 일치합니다."
            );
        }

        if (similarity > 0.0) {
            evidence.add(
                    "사용자 감정 프로필과 도서의 감정 분석 결과 사이에 유사성이 있습니다."
                            + " 다만 이것만으로 유사성이 높다고 단정하지 않습니다."
            );
        }

        if (book.getRatingCount() > 0) {
            evidence.add(
                    "등록된 평점 %d건의 평균은 %s점이며, 10점 만점입니다."
                            .formatted(
                                    book.getRatingCount(),
                                    BigDecimal.valueOf(averageRating)
                                            .stripTrailingZeros()
                                            .toPlainString()
                            )
            );
        }

        if (book.getReviewCount() > 0) {
            evidence.add(
                    "등록된 리뷰 수는 %d건입니다."
                            .formatted(book.getReviewCount())
            );
        }

        if (evidence.isEmpty()) {
            evidence.add(
                    "사용자 취향과 도서의 평점·리뷰 수를 종합하는 추천 계산의 후보입니다."
                            + " 구체적인 취향 일치나 높은 평점은 확인되지 않았습니다."
            );
        }

        return new ScoredBook(book, score, evidence);
    }

    public record RankingResult(
            RecommendationStrategy strategy,
            List<ScoredBook> books
    ) {
    }

    public record ScoredBook(
            Book book,
            BigDecimal score,
            List<String> evidence
    ) {
        public ScoredBook {
            evidence = List.copyOf(evidence);
        }
    }
}
