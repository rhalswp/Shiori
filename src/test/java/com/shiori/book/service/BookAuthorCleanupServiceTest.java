package com.shiori.book.service;

import com.shiori.book.support.LibraryNaruBookMapper;
import com.shiori.search.entity.SearchDocumentType;
import com.shiori.search.event.SearchIndexTaskRequestedEvent;
import com.shiori.search.service.SearchIndexTaskEnqueueService;
import org.junit.jupiter.api.Test;
import org.springframework.context.ApplicationEventPublisher;
import com.shiori.book.repository.BookCleanupRepository;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class BookAuthorCleanupServiceTest {

    private final BookCleanupRepository repository = mock(BookCleanupRepository.class);
    private final SearchIndexTaskEnqueueService index = mock(SearchIndexTaskEnqueueService.class);
    private final ApplicationEventPublisher events = mock(ApplicationEventPublisher.class);
    private final BookAuthorCleanupService service = new BookAuthorCleanupService(
            repository, new LibraryNaruBookMapper(), index, events);

    @Test
    void updatesOnlyAuthorAndRequestsIndex() {
        when(repository.updateAuthorIfUnchanged(1L, "지은이: 한강", "한강")).thenReturn(1);
        assertTrue(service.clean(1L, "지은이: 한강"));
        verify(repository).updateAuthorIfUnchanged(1L, "지은이: 한강", "한강");
        verify(index).enqueue(SearchDocumentType.BOOK, 1L);
        verify(events).publishEvent(new SearchIndexTaskRequestedEvent(SearchDocumentType.BOOK, 1L));
        verifyNoMoreInteractions(repository, index, events);
    }

    @Test
    void skipsUnchangedAndEmptyAuthors() {
        assertFalse(service.clean(1L, "한강"));
        assertFalse(service.clean(1L, null));
        assertFalse(service.clean(1L, "역자: 번역자"));
        verifyNoInteractions(repository, index, events);
    }

    @Test
    void skipsIndexWhenOriginalValueHasChanged() {
        assertFalse(service.clean(1L, "지은이: 한강"));
        verify(repository).updateAuthorIfUnchanged(1L, "지은이: 한강", "한강");
        verifyNoInteractions(index, events);
    }

    @Test
    void propagatesQueueFailureSoTransactionCanRollBack() {
        when(repository.updateAuthorIfUnchanged(1L, "지은이: 한강", "한강")).thenReturn(1);
        doThrow(new IllegalStateException("색인 등록 실패")).when(index).enqueue(SearchDocumentType.BOOK, 1L);
        assertThrows(IllegalStateException.class, () -> service.clean(1L, "지은이: 한강"));
        verifyNoInteractions(events);
    }
}
