package com.shiori.search.event;

import com.shiori.search.entity.SearchDocumentType;
import com.shiori.search.service.SearchIndexTaskProcessor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
public class ReviewSearchIndexChangedEventListener {

    private static final Logger log =
            LoggerFactory.getLogger(ReviewSearchIndexChangedEventListener.class);

    private final SearchIndexTaskProcessor processor;

    public ReviewSearchIndexChangedEventListener(
            SearchIndexTaskProcessor processor
    ) {
        this.processor = processor;
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void handle(ReviewSearchIndexChangedEvent event) {
        process(SearchDocumentType.REVIEW, event.reviewId());
        process(SearchDocumentType.BOOK, event.bookId());
        process(SearchDocumentType.USER, event.authorUserId());
        for (Long hashtagId : event.hashtagIds()) {
            process(SearchDocumentType.HASHTAG, hashtagId);
        }
    }

    private void process(
            SearchDocumentType documentType,
            Long documentId
    ) {
        try {
            processor.processNow(documentType, documentId);
        } catch (RuntimeException exception) {
            log.warn(
                    "검색 색인 작업의 즉시 처리를 시작하지 못했습니다: "
                            + "type={}, documentId={}",
                    documentType,
                    documentId,
                    exception
            );
        }
    }
}