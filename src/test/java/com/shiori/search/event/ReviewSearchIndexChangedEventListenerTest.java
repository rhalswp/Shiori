package com.shiori.search.event;

import com.shiori.search.service.SearchIndexService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

@SpringBootTest
class ReviewSearchIndexChangedEventListenerTest {

    @Autowired
    private ApplicationEventPublisher eventPublisher;

    @Autowired
    private PlatformTransactionManager transactionManager;

    @MockitoBean
    private SearchIndexService searchIndexService;

    @Test
    void synchronizesOnlyAfterCommit() {
        TransactionTemplate transaction =
                new TransactionTemplate(transactionManager);

        transaction.executeWithoutResult(status -> {
            eventPublisher.publishEvent(
                    new ReviewSearchIndexChangedEvent(12L, 20L, 7L)
            );

            verify(searchIndexService, never()).syncReview(anyLong());
            verify(searchIndexService, never()).syncBook(anyLong());
            verify(searchIndexService, never()).syncUser(anyLong());
        });

        verify(searchIndexService).syncReview(12L);
        verify(searchIndexService).syncBook(20L);
        verify(searchIndexService).syncUser(7L);
    }

    @Test
    void doesNotSynchronizeAfterRollback() {
        TransactionTemplate transaction =
                new TransactionTemplate(transactionManager);

        assertThrows(RuntimeException.class, () ->
                transaction.executeWithoutResult(status -> {
                    eventPublisher.publishEvent(
                            new ReviewSearchIndexChangedEvent(12L, 20L, 7L)
                    );
                    throw new RuntimeException("rollback");
                })
        );

        verify(searchIndexService, never()).syncReview(anyLong());
        verify(searchIndexService, never()).syncBook(anyLong());
        verify(searchIndexService, never()).syncUser(anyLong());
    }
}