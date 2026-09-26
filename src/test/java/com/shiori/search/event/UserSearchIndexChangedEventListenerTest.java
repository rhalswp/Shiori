package com.shiori.search.event;

import com.shiori.search.service.SearchIndexService;
import org.junit.jupiter.api.Test;

import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

class UserSearchIndexChangedEventListenerTest {

    private final SearchIndexService searchIndexService =
            mock(SearchIndexService.class);

    private final UserSearchIndexChangedEventListener listener =
            new UserSearchIndexChangedEventListener(searchIndexService);

    @Test
    void synchronizesUserAndReviewAuthorDocuments() {
        listener.handle(new UserSearchIndexChangedEvent(48L));

        verify(searchIndexService).syncUser(48L);
        verify(searchIndexService).syncReviewAuthors(48L);
    }

    @Test
    void synchronizesReviewAuthorsEvenIfUserIndexFails() {
        doThrow(new IllegalStateException("Search index unavailable"))
                .when(searchIndexService)
                .syncUser(48L);

        listener.handle(new UserSearchIndexChangedEvent(48L));

        verify(searchIndexService).syncReviewAuthors(48L);
    }
}