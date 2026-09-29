package com.shiori.search.service;

import com.shiori.search.entity.SearchDocumentType;
import com.shiori.search.entity.SearchIndexTask;
import com.shiori.search.repository.SearchIndexTaskRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;

@Service
public class SearchIndexTaskProcessor {

    private static final Logger log =
            LoggerFactory.getLogger(SearchIndexTaskProcessor.class);

    private final SearchIndexTaskRepository taskRepository;
    private final SearchIndexService searchIndexService;

    public SearchIndexTaskProcessor(
            SearchIndexTaskRepository taskRepository,
            SearchIndexService searchIndexService
    ) {
        this.taskRepository = taskRepository;
        this.searchIndexService = searchIndexService;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void processNow(
            SearchDocumentType documentType,
            Long documentId
    ) {
        taskRepository.findForUpdate(documentType, documentId)
                .ifPresent(this::process);
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void processDue() {
        OffsetDateTime now = OffsetDateTime.now(ZoneOffset.UTC);

        for (SearchIndexTask task :
                taskRepository.findDueForUpdate(now)) {
            process(task);
        }
    }

    private void process(SearchIndexTask task) {
        try {
            switch (task.getDocumentType()) {
                case BOOK ->
                        searchIndexService.syncBook(
                                task.getDocumentId()
                        );
                case REVIEW ->
                        searchIndexService.syncReview(
                                task.getDocumentId()
                        );
                case USER ->
                        searchIndexService.syncUser(
                                task.getDocumentId()
                        );
                case HASHTAG ->
                        searchIndexService.syncHashtag(
                                task.getDocumentId()
                        );
            }

            taskRepository.delete(task);
        } catch (RuntimeException exception) {
            int attempt = Math.min(task.getAttemptCount(), 6);
            long delayMinutes = Math.min(1L << attempt, 60L);

            task.reschedule(
                    errorMessage(exception),
                    OffsetDateTime.now(ZoneOffset.UTC)
                            .plusMinutes(delayMinutes)
            );

            log.warn(
                    "검색 색인 작업 실패: type={}, documentId={}, attempt={}",
                    task.getDocumentType(),
                    task.getDocumentId(),
                    task.getAttemptCount(),
                    exception
            );
        }
    }

    private String errorMessage(RuntimeException exception) {
        String message = exception.getMessage();
        String value = exception.getClass().getSimpleName()
                + (message == null ? "" : ": " + message);

        return value.length() <= 500
                ? value
                : value.substring(0, 500);
    }
}