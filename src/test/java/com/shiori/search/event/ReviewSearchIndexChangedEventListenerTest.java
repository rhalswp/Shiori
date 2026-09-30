package com.shiori.search.event;

import com.shiori.search.entity.SearchDocumentType;
import com.shiori.search.service.SearchIndexTaskProcessor;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import java.util.Set;

@SpringBootTest
class ReviewSearchIndexChangedEventListenerTest {

    @Autowired
    private ApplicationEventPublisher eventPublisher;

    @Autowired
    private PlatformTransactionManager transactionManager;

    @MockitoBean
    private SearchIndexTaskProcessor processor;

    @Test
    void processesOnlyAfterCommit() {
        TransactionTemplate transaction =
                new TransactionTemplate(transactionManager);

        transaction.executeWithoutResult(status -> {
            eventPublisher.publishEvent(
                    new ReviewSearchIndexChangedEvent(
                            12L,
                            20L,
                            7L,
                            Set.of(30L, 31L)
                    )
            );

            verify(processor, never()).processNow(any(), anyLong());
        });

        verify(processor).processNow(SearchDocumentType.REVIEW, 12L);
        verify(processor).processNow(SearchDocumentType.BOOK, 20L);
        verify(processor).processNow(SearchDocumentType.USER, 7L);
        verify(processor).processNow(
                SearchDocumentType.HASHTAG,
                30L
        );
        verify(processor).processNow(
                SearchDocumentType.HASHTAG,
                31L
        );
    }

    @Test
    void doesNotProcessAfterRollback() {
        TransactionTemplate transaction =
                new TransactionTemplate(transactionManager);

        assertThrows(RuntimeException.class, () ->
                transaction.executeWithoutResult(status -> {
                    eventPublisher.publishEvent(
                            new ReviewSearchIndexChangedEvent(
                                    12L,
                                    20L,
                                    7L,
                                    Set.of(30L)
                            )
                    );
                    throw new RuntimeException("rollback");
                })
        );

        verify(processor, never()).processNow(any(), anyLong());
    }
}