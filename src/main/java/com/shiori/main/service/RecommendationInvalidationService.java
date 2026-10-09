package com.shiori.main.service;

import com.shiori.main.repository.RecommendationEmptyCacheRepository;
import com.shiori.main.repository.RecommendationRefreshRepository;
import com.shiori.main.repository.UserRecommendationRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class RecommendationInvalidationService {

    private final RecommendationRefreshRepository refreshRepository;
    private final RecommendationEmptyCacheRepository emptyCacheRepository;
    private final UserRecommendationRepository recommendationRepository;

    public void markRefreshNeeded(Long userId) {
        refreshRepository.markRefreshNeeded(userId);
        emptyCacheRepository.clear(userId);
    }

    @Transactional(
            readOnly = true,
            propagation = Propagation.REQUIRES_NEW
    )
    public void markRefreshNeededIfCurrentBook(Long userId, Long bookId) {
        boolean wasCurrentBook = recommendationRepository.findEligibleBeforeRead(
                        userId,
                        bookId,
                        PageRequest.of(0, 1)
                ).stream()
                .findFirst()
                .map(recommendation ->
                        recommendation.getBook().getId().equals(bookId)
                )
                .orElse(false);

        if (wasCurrentBook) {
            markRefreshNeeded(userId);
        }
    }
}
