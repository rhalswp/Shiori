package com.shiori.main.event;

import com.shiori.main.repository.RecommendationEmptyCacheRepository;
import com.shiori.main.service.RecommendationInvalidationService;
import com.shiori.search.event.ReviewSearchIndexChangedEvent;
import com.shiori.search.event.UserSearchIndexChangedEvent;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
@RequiredArgsConstructor
public class RecommendationCacheInvalidationListener {

    private static final Logger log = LoggerFactory.getLogger(
            RecommendationCacheInvalidationListener.class
    );

    private final RecommendationInvalidationService invalidationService;
    private final RecommendationEmptyCacheRepository emptyCacheRepository;

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onReviewChanged(ReviewSearchIndexChangedEvent event) {
        invalidate(event.authorUserId());
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onUserChanged(UserSearchIndexChangedEvent event) {
        invalidate(event.userId());
    }

    private void invalidate(Long userId) {
        try {
            invalidationService.deleteCachedRecommendations(userId);
            emptyCacheRepository.clear(userId);
        } catch (RuntimeException exception) {
            log.warn(
                    "개인 추천 캐시를 무효화하지 못했습니다: userId={}",
                    userId,
                    exception
            );
        }
    }
}