package com.shiori.search.config;

import com.shiori.search.service.SearchIndexService;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@ConditionalOnProperty(
        prefix = "search",
        name = "reindex-on-startup",
        havingValue = "true"
)
public class SearchIndexStartupRunner {

    private final SearchIndexService searchIndexService;

    @EventListener(ApplicationReadyEvent.class)
    public void reindex() {
        searchIndexService.reindexAll();
    }
}