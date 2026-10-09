package com.shiori.book.event;

import com.shiori.ai.client.GeminiClient;
import com.shiori.book.repository.BookReportCacheRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import static org.mockito.Mockito.*;

@SpringBootTest
class BookReportInvalidationTransactionTest {

    @Autowired private PlatformTransactionManager transactionManager;
    @Autowired private ApplicationEventPublisher publisher;
    @MockitoBean private BookReportCacheRepository cacheRepository;
    @MockitoBean private GeminiClient geminiClient;

    @Test
    void invalidatesOnlyAfterSuccessfulCommit() {
        new TransactionTemplate(transactionManager).executeWithoutResult(status -> {
            publisher.publishEvent(new BookReportChangedEvent(10L));
            verifyNoInteractions(cacheRepository);
        });
        verify(cacheRepository).invalidate(10L);
    }

    @Test
    void doesNotInvalidateAfterRollback() {
        new TransactionTemplate(transactionManager).executeWithoutResult(status -> {
            publisher.publishEvent(new BookReportChangedEvent(10L));
            status.setRollbackOnly();
        });
        verifyNoInteractions(cacheRepository, geminiClient);
    }
}
