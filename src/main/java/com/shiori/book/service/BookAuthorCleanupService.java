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
public class BookAuthorCleanupService {

    private final BookCleanupRepository cleanupRepository;
    private final LibraryNaruBookMapper mapper;
    private final SearchIndexTaskEnqueueService indexTaskService;
    private final ApplicationEventPublisher eventPublisher;

    @Transactional
    public boolean clean(Long bookId, String before) {
        String after = mapper.normalizeAuthor(before);
        if (after == null || Objects.equals(before, after)) {
            return false;
        }

        // 조회 이후 수동 수정된 저자명은 덮어쓰지 않는다.
        int updated = cleanupRepository.updateAuthorIfUnchanged(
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
