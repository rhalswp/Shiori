package com.shiori.search.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class SearchIndexTaskRetryScheduler {

    private static final Logger log =
            LoggerFactory.getLogger(SearchIndexTaskRetryScheduler.class);

    private final SearchIndexTaskProcessor processor;

    public SearchIndexTaskRetryScheduler(
            SearchIndexTaskProcessor processor
    ) {
        this.processor = processor;
    }

    @Scheduled(fixedDelayString = "${search.index.retry-delay-ms:60000}")
    public void retry() {
        try {
            processor.processDue();
        } catch (RuntimeException exception) {
            log.warn("대기 중인 검색 색인 작업을 처리하지 못했습니다.", exception);
        }
    }
}