package com.shiori.main.event;

import com.shiori.book.event.BookReadCompletedEvent;
import com.shiori.main.service.RecommendationInvalidationService;
import com.shiori.user.event.UserPreferencesChangedEvent;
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

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onPreferencesChanged(UserPreferencesChangedEvent event) {
        markRefreshNeeded(event.userId());
    }

    private void markRefreshNeeded(Long userId) {
        try {
            invalidationService.markRefreshNeeded(userId);
        } catch (RuntimeException exception) {
            log.warn(
                    "개인 추천 갱신 필요 상태를 기록하지 못했습니다: userId={}",
                    userId,
                    exception
            );
        }
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onBookReadCompleted(BookReadCompletedEvent event) {
        try {
            invalidationService.markRefreshNeededIfCurrentBook(
                    event.userId(),
                    event.bookId()
            );
        } catch (RuntimeException exception) {
            log.warn(
                    "읽음 완료 후 추천 갱신 상태를 기록하지 못했습니다: userId={}, bookId={}",
                    event.userId(),
                    event.bookId(),
                    exception
            );
        }
    }
}
