package com.shiori.book.service;

import com.shiori.book.support.LibraryNaruBookMapper;
import com.shiori.search.entity.SearchDocumentType;
import com.shiori.search.event.SearchIndexTaskRequestedEvent;
import com.shiori.search.service.SearchIndexTaskEnqueueService;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Objects;

@Service
public class BookAuthorCleanupService {

    private final JdbcTemplate jdbcTemplate;
    private final LibraryNaruBookMapper mapper;
    private final SearchIndexTaskEnqueueService indexTaskService;
    private final ApplicationEventPublisher eventPublisher;

    public BookAuthorCleanupService(
            JdbcTemplate jdbcTemplate, LibraryNaruBookMapper mapper,
            SearchIndexTaskEnqueueService indexTaskService,
            ApplicationEventPublisher eventPublisher
    ) {
        this.jdbcTemplate = jdbcTemplate;
        this.mapper = mapper;
        this.indexTaskService = indexTaskService;
        this.eventPublisher = eventPublisher;
    }

    @Transactional
    public boolean clean(Long bookId, String before) {
        String after = mapper.normalizeAuthor(before);
        if (after == null || Objects.equals(before, after)) {
            return false;
        }

        // 조회 이후 수동 수정된 저자명은 덮어쓰지 않는다.
        int updated = jdbcTemplate.update("""
                UPDATE books SET author = ?, updated_at = CURRENT_TIMESTAMP
                WHERE id = ? AND author IS NOT DISTINCT FROM ?
                """, after, bookId, before);
        if (updated == 0) {
            return false;
        }

        indexTaskService.enqueue(SearchDocumentType.BOOK, bookId);
        eventPublisher.publishEvent(new SearchIndexTaskRequestedEvent(SearchDocumentType.BOOK, bookId));
        return true;
    }
}
