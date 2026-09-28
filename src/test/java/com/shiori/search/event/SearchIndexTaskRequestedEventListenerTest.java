package com.shiori.search.event;

import com.shiori.search.entity.SearchDocumentType;
import com.shiori.search.service.SearchIndexTaskProcessor;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

class SearchIndexTaskRequestedEventListenerTest {

    private final SearchIndexTaskProcessor processor =
            mock(SearchIndexTaskProcessor.class);

    private final SearchIndexTaskRequestedEventListener listener =
            new SearchIndexTaskRequestedEventListener(processor);

    @Test
    void processesRequestedDocument() {
        SearchIndexTaskRequestedEvent event =
                new SearchIndexTaskRequestedEvent(
                        SearchDocumentType.REVIEW,
                        10L
                );

        listener.handle(event);

        verify(processor).processNow(
                SearchDocumentType.REVIEW,
                10L
        );
    }

    @Test
    void keepsRequestFailureFromBreakingCaller() {
        doThrow(new IllegalStateException("Elasticsearch unavailable"))
                .when(processor)
                .processNow(
                        SearchDocumentType.USER,
                        2L
                );

        SearchIndexTaskRequestedEvent event =
                new SearchIndexTaskRequestedEvent(
                        SearchDocumentType.USER,
                        2L
                );

        assertDoesNotThrow(
                () -> listener.handle(event)
        );

        verify(processor).processNow(
                SearchDocumentType.USER,
                2L
        );
    }
}