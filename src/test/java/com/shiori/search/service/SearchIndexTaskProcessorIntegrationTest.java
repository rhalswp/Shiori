package com.shiori.search.service;

import com.shiori.search.entity.SearchDocumentType;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.concurrent.ThreadLocalRandom;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.reset;
import static org.mockito.Mockito.verify;

@SpringBootTest
class SearchIndexTaskProcessorIntegrationTest {

    @Autowired
    private SearchIndexTaskEnqueueService enqueueService;

    @Autowired
    private SearchIndexTaskProcessor processor;

    @Autowired
    private PlatformTransactionManager transactionManager;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @MockitoBean
    private SearchIndexService searchIndexService;

    private Long documentId;

    @BeforeEach
    void setUp() {
        documentId = ThreadLocalRandom.current()
                .nextLong(1_000_000_000L, Long.MAX_VALUE);
    }

    @AfterEach
    void cleanUp() {
        jdbcTemplate.update(
                """
                DELETE FROM search_index_tasks
                WHERE document_id = ?
                """,
                documentId
        );
    }

    @Test
    void failedIndexingRemainsQueuedAndCanBeRetried() {
        TransactionTemplate transaction =
                new TransactionTemplate(transactionManager);

        transaction.executeWithoutResult(status ->
                enqueueService.enqueue(
                        SearchDocumentType.REVIEW,
                        documentId
                )
        );

        doThrow(new IllegalStateException("Elasticsearch unavailable"))
                .when(searchIndexService)
                .syncReview(documentId);

        processor.processNow(SearchDocumentType.REVIEW, documentId);

        assertEquals(1, taskCount());
        assertEquals(
                1,
                jdbcTemplate.queryForObject(
                        """
                        SELECT attempt_count
                        FROM search_index_tasks
                        WHERE document_type = 'REVIEW'
                          AND document_id = ?
                        """,
                        Integer.class,
                        documentId
                )
        );

        reset(searchIndexService);

        processor.processNow(SearchDocumentType.REVIEW, documentId);

        verify(searchIndexService).syncReview(documentId);
        assertEquals(0, taskCount());
    }

    @Test
    void processesHashtagIndexTask() {
        TransactionTemplate transaction =
                new TransactionTemplate(transactionManager);

        transaction.executeWithoutResult(status ->
                enqueueService.enqueue(
                        SearchDocumentType.HASHTAG,
                        documentId
                )
        );

        processor.processNow(
                SearchDocumentType.HASHTAG,
                documentId
        );

        verify(searchIndexService)
                .syncHashtag(documentId);

        int remainingTasks = jdbcTemplate.queryForObject(
                """
                SELECT count(*)
                FROM search_index_tasks
                WHERE document_type = 'HASHTAG'
                  AND document_id = ?
                """,
                Integer.class,
                documentId
        );

        assertEquals(0, remainingTasks);
    }

    @Test
    void rolledBackChangeDoesNotLeaveIndexTask() {
        TransactionTemplate transaction =
                new TransactionTemplate(transactionManager);

        assertThrows(RuntimeException.class, () ->
                transaction.executeWithoutResult(status -> {
                    enqueueService.enqueue(
                            SearchDocumentType.REVIEW,
                            documentId
                    );
                    throw new RuntimeException("rollback");
                })
        );

        assertEquals(0, taskCount());
    }

    private int taskCount() {
        return jdbcTemplate.queryForObject(
                """
                SELECT count(*)
                FROM search_index_tasks
                WHERE document_type = 'REVIEW'
                  AND document_id = ?
                """,
                Integer.class,
                documentId
        );
    }
}