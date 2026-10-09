package com.shiori.book.event;

import com.shiori.book.repository.BookReportCacheRepository;
import com.shiori.search.event.ReviewSearchIndexChangedEvent;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.mockito.Mockito.*;

class BookReportInvalidationListenerTest {

    private final BookReportCacheRepository repository = mock(BookReportCacheRepository.class);
    private final BookReportInvalidationListener listener = new BookReportInvalidationListener(repository);

    @Test
    void invalidatesForReviewReadAndReactionChanges() {
        listener.onReviewChanged(new ReviewSearchIndexChangedEvent(1L, 10L, 2L));
        listener.onReadCompleted(new BookReadCompletedEvent(2L, 10L));
        listener.onReportChanged(new BookReportChangedEvent(10L));
        verify(repository, times(3)).invalidate(10L);
    }

    @Test
    void ignoresUnlinkedReview() {
        listener.onReviewChanged(new ReviewSearchIndexChangedEvent(1L, null, 2L));
        verifyNoInteractions(repository);
    }

    @Test
    void doesNotPropagateRedisFailureAfterCommit() {
        doThrow(new IllegalStateException("Redis")).when(repository).invalidate(10L);
        assertDoesNotThrow(() -> listener.onReportChanged(new BookReportChangedEvent(10L)));
    }
}
