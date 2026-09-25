package com.shiori.search.event;

import com.shiori.search.service.SearchIndexService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
public class UserSearchIndexChangedEventListener {

    private static final Logger log =
            LoggerFactory.getLogger(
                    UserSearchIndexChangedEventListener.class
            );

    private final SearchIndexService searchIndexService;

    public UserSearchIndexChangedEventListener(
            SearchIndexService searchIndexService
    ) {
        this.searchIndexService = searchIndexService;
    }

    @TransactionalEventListener(
            phase = TransactionPhase.AFTER_COMMIT
    )
    public void handle(UserSearchIndexChangedEvent event) {
        try {
            searchIndexService.syncUser(event.userId());
        } catch (RuntimeException exception) {
            log.warn(
                    "사용자 변경 후 사용자 검색 색인을 동기화하지 못했습니다.",
                    exception
            );
        }

        try {
            searchIndexService.syncReviewAuthors(event.userId());
        } catch (RuntimeException exception) {
            log.warn(
                    "사용자 변경 후 리뷰 작성자 검색 색인을 동기화하지 못했습니다.",
                    exception
            );
        }
    }
}