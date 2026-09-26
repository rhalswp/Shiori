package com.shiori.search.event;

import com.shiori.search.service.SearchIndexService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
public class ReviewSearchIndexChangedEventListener {

    private static final Logger log =
            LoggerFactory.getLogger(ReviewSearchIndexChangedEventListener.class);

    private final SearchIndexService searchIndexService;

    public ReviewSearchIndexChangedEventListener(
            SearchIndexService searchIndexService
    ) {
        this.searchIndexService = searchIndexService;
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void handle(ReviewSearchIndexChangedEvent event) {
        try {
            searchIndexService.syncReview(event.reviewId());
        } catch (RuntimeException exception) {
            log.warn("리뷰 변경 후 리뷰 검색 색인을 동기화하지 못했습니다.", exception);
        }

        try {
            searchIndexService.syncBook(event.bookId());
        } catch (RuntimeException exception) {
            log.warn("리뷰 변경 후 도서 검색 색인을 동기화하지 못했습니다.", exception);
        }

        try {
            searchIndexService.syncUser(event.authorUserId());
        } catch (RuntimeException exception) {
            log.warn("리뷰 변경 후 사용자 검색 색인을 동기화하지 못했습니다.", exception);
        }
    }
}