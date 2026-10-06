package com.shiori.book.service;

import com.shiori.book.repository.BookCleanupRepository;
import com.shiori.book.support.LibraryNaruBookMapper;
import com.shiori.search.entity.SearchDocumentType;
import com.shiori.search.event.SearchIndexTaskRequestedEvent;
import com.shiori.search.service.SearchIndexTaskEnqueueService;
import org.springframework.context.ApplicationEventPublisher;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Objects;

@Service
@RequiredArgsConstructor
public class BookContentsCleanupService {

    private final BookCleanupRepository cleanupRepository;
    private final LibraryNaruBookMapper mapper;
    private final SearchIndexTaskEnqueueService indexTaskService;
    private final ApplicationEventPublisher eventPublisher;

    @Transactional
    public boolean clean(Long bookId, String before) {
        String after = mapper.normalizeContents(before);
        // 비어 있는 소개나 정제 후 빈 값은 이번 작업에서 변경하지 않는다.
        if (after == null || Objects.equals(before, after)) {
            return false;
        }

        int updated = cleanupRepository.updateContentsIfUnchanged(
                bookId,
                before,
                after
        );
        if (updated == 0) {
            return false;
        }

        indexTaskService.enqueue(SearchDocumentType.BOOK, bookId);
        eventPublisher.publishEvent(new SearchIndexTaskRequestedEvent(
                SearchDocumentType.BOOK,
                bookId
        ));
        return true;
    }
}
