package com.shiori.main.service;

import com.shiori.book.entity.ShelfStatus;
import com.shiori.book.repository.UserBookRepository;
import com.shiori.main.entity.RecommendationStrategy;
import com.shiori.main.repository.RecommendationProfileRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class RecommendationStrategyService {

    private final UserBookRepository userBookRepository;
    private final RecommendationProfileRepository profileRepository;

    public RecommendationStrategy resolve(Long userId) {
        long readCount = userBookRepository.countByUser_IdAndShelfStatus(
                userId, ShelfStatus.READ
        );

        if (readCount >= 3) {
            return RecommendationStrategy.PERSONAL;
        }

        boolean hasPreferences =
                !profileRepository.findPreferredGenreIds(userId).isEmpty()
                        || !profileRepository.findPreferredEmotionIds(userId).isEmpty();

        return hasPreferences
                ? RecommendationStrategy.PREFERENCE
                : RecommendationStrategy.POPULAR;
    }
}