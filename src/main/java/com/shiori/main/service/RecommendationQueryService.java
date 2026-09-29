package com.shiori.main.service;

import com.shiori.global.exception.BusinessException;
import com.shiori.global.exception.ErrorCode;
import com.shiori.main.entity.UserRecommendation;
import com.shiori.main.repository.UserRecommendationRepository;
import com.shiori.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import com.shiori.main.repository.RecommendationEmptyCacheRepository;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class RecommendationQueryService {

    private final UserRepository userRepository;
    private final UserRecommendationRepository recommendationRepository;
    private final RecommendationRefreshService refreshService;
    private final RecommendationEmptyCacheRepository emptyCacheRepository;

    public Optional<UserRecommendation> findHeroRecommendation(Long userId) {
        userRepository.findByIdAndDeletedAtIsNull(userId)
                .orElseThrow(() -> new BusinessException(
                        ErrorCode.USER_NOT_FOUND
                ));

        Optional<UserRecommendation> cached = findFirstActive(userId);
        if (cached.isPresent()) {
            emptyCacheRepository.clear(userId);
            return cached;
        }

        if (emptyCacheRepository.exists(userId)) {
            return Optional.empty();
        }

        refreshService.refresh(userId);

        Optional<UserRecommendation> refreshed = findFirstActive(userId);
        if (refreshed.isEmpty()) {
            emptyCacheRepository.mark(userId);
        } else {
            emptyCacheRepository.clear(userId);
        }

        return refreshed;
    }

    private Optional<UserRecommendation> findFirstActive(Long userId) {
        return recommendationRepository.findActiveByUserId(
                userId,
                OffsetDateTime.now(ZoneOffset.UTC),
                PageRequest.of(0, 1)
        ).stream().findFirst();
    }
}