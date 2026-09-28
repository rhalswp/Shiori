package com.shiori.search.event;

import com.shiori.search.service.SearchIndexTaskProcessor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
public class SearchIndexTaskRequestedEventListener {

    private static final Logger log =
            LoggerFactory.getLogger(
                    SearchIndexTaskRequestedEventListener.class
            );

    private final SearchIndexTaskProcessor processor;

    public SearchIndexTaskRequestedEventListener(
            SearchIndexTaskProcessor processor
    ) {
        this.processor = processor;
    }

    @TransactionalEventListener(
            phase = TransactionPhase.AFTER_COMMIT
    )
    public void handle(
            SearchIndexTaskRequestedEvent event
    ) {
        try {
            processor.processNow(
                    event.documentType(),
                    event.documentId()
            );
        } catch (RuntimeException exception) {
            log.warn(
                    "검색 색인 작업의 즉시 처리를 시작하지 못했습니다: "
                            + "type={}, documentId={}",
                    event.documentType(),
                    event.documentId(),
                    exception
            );
        }
    }
}