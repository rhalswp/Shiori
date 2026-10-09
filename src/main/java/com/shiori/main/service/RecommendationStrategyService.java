package com.shiori.main.service;

import com.shiori.book.entity.ShelfStatus;
import com.shiori.book.repository.UserBookRepository;
import com.shiori.main.entity.RecommendationStrategy;
import com.shiori.main.repository.RecommendationProfileRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import lombok.extern.slf4j.Slf4j;

import java.util.Optional;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class RecommendationStrategyService {

    private final UserBookRepository userBookRepository;
    private final RecommendationProfileRepository profileRepository;

    public Optional<RecommendationStrategy> resolve(Long userId) {
        boolean hasGenres =
                !profileRepository.findPreferredGenreIds(userId).isEmpty();
        boolean hasEmotions =
                !profileRepository.findPreferredEmotionIds(userId).isEmpty();

        if (!hasGenres || !hasEmotions) {
            log.warn(
                    "개인 추천 필수 선호 정보가 없습니다: userId={}, genres={}, emotions={}",
                    userId,
                    hasGenres,
                    hasEmotions
            );
            return Optional.empty();
        }

        long readCount = userBookRepository.countByUser_IdAndShelfStatus(
                userId, ShelfStatus.READ
        );

        return Optional.of(
                readCount >= 3
                        ? RecommendationStrategy.PERSONAL
                        : RecommendationStrategy.PREFERENCE
        );
    }
}