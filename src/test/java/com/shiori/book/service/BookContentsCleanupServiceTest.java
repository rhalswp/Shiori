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

class BookContentsCleanupServiceTest {

    private final BookCleanupRepository repository = mock(BookCleanupRepository.class);
    private final SearchIndexTaskEnqueueService index = mock(SearchIndexTaskEnqueueService.class);
    private final ApplicationEventPublisher events = mock(ApplicationEventPublisher.class);
    private final BookContentsCleanupService service = new BookContentsCleanupService(
            repository, new LibraryNaruBookMapper(), index, events);

    @Test
    void updatesOnlyContentsAndRequestsIndex() {
        String before = "&lt;달과 6펜스&gt; 소개";
        when(repository.updateContentsIfUnchanged(477L, before, "<달과 6펜스> 소개")).thenReturn(1);
        assertTrue(service.clean(477L, before));
        verify(repository).updateContentsIfUnchanged(477L, before, "<달과 6펜스> 소개");
        verify(index).enqueue(SearchDocumentType.BOOK, 477L);
        verify(events).publishEvent(new SearchIndexTaskRequestedEvent(SearchDocumentType.BOOK, 477L));
        verifyNoMoreInteractions(repository, index, events);
    }

    @Test
    void preservesManualPlainTextAndMissingContents() {
        assertFalse(service.clean(1L, "직접 채운 소개"));
        assertFalse(service.clean(1L, null));
        assertFalse(service.clean(1L, "<p>&nbsp;</p>"));
        verifyNoInteractions(repository, index, events);
    }

    @Test
    void skipsIndexWhenContentsWereEditedConcurrently() {
        assertFalse(service.clean(1L, "&amp;"));
        verify(repository).updateContentsIfUnchanged(1L, "&amp;", "&");
        verifyNoInteractions(index, events);
    }

    @Test
    void propagatesIndexQueueFailureForRollback() {
        when(repository.updateContentsIfUnchanged(1L, "&amp;", "&")).thenReturn(1);
        doThrow(new IllegalStateException("색인 등록 실패")).when(index).enqueue(SearchDocumentType.BOOK, 1L);
        assertThrows(IllegalStateException.class, () -> service.clean(1L, "&amp;"));
        verifyNoInteractions(events);
    }
}
