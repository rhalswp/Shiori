package com.shiori.search.config;

import com.shiori.search.service.SearchIndexService;
import org.junit.jupiter.api.Test;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.never;

class SearchIndexStartupRunnerTest {

    private final SearchIndexService indexService =
            mock(SearchIndexService.class);

    @Test
    void reindexesWhenAnIndexWasCreated() {
        when(indexService.ensureIndices()).thenReturn(true);

        new SearchIndexStartupRunner(indexService, false).initialize();

        verify(indexService).reindexAll();
    }

    @Test
    void skipsReindexWhenIndicesExistAndSettingIsDisabled() {
        when(indexService.ensureIndices()).thenReturn(false);

        new SearchIndexStartupRunner(indexService, false).initialize();

        verify(indexService, never()).reindexAll();
    }

    @Test
    void reindexesWhenSettingIsEnabled() {
        new SearchIndexStartupRunner(indexService, true).initialize();

        verify(indexService).reindexAll();
    }
}