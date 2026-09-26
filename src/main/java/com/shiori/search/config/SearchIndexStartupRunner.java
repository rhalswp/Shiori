package com.shiori.search.config;

import com.shiori.search.service.SearchIndexService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.event.EventListener;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.stereotype.Component;

@Component
public class SearchIndexStartupRunner {

    private final SearchIndexService searchIndexService;
    private final boolean reindexOnStartup;

    public SearchIndexStartupRunner(
            SearchIndexService searchIndexService,
            @Value("${search.reindex-on-startup:false}")
            boolean reindexOnStartup
    ) {
        this.searchIndexService = searchIndexService;
        this.reindexOnStartup = reindexOnStartup;
    }

    @EventListener(ApplicationReadyEvent.class)
    public void initialize() {
        boolean indexCreated = searchIndexService.ensureIndices();

        if (indexCreated || reindexOnStartup) {
            searchIndexService.reindexAll();
        }
    }
}