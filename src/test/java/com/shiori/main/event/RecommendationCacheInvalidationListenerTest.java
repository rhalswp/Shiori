package com.shiori.main.event;

import com.shiori.main.repository.RecommendationEmptyCacheRepository;
import com.shiori.main.service.RecommendationInvalidationService;
import com.shiori.search.event.ReviewSearchIndexChangedEvent;
import com.shiori.search.event.UserSearchIndexChangedEvent;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

@ExtendWith(MockitoExtension.class)
class RecommendationCacheInvalidationListenerTest {

    @Mock
    private RecommendationInvalidationService invalidationService;

    @Mock
    private RecommendationEmptyCacheRepository emptyCacheRepository;

    @InjectMocks
    private RecommendationCacheInvalidationListener listener;

    @Test
    void invalidatesReviewAuthorRecommendation() {
        listener.onReviewChanged(
                new ReviewSearchIndexChangedEvent(11L, 22L, 33L)
        );

        verify(invalidationService).deleteCachedRecommendations(33L);
        verify(emptyCacheRepository).clear(33L);
    }

    @Test
    void invalidatesChangedUserRecommendation() {
        listener.onUserChanged(new UserSearchIndexChangedEvent(44L));

        verify(invalidationService).deleteCachedRecommendations(44L);
        verify(emptyCacheRepository).clear(44L);
    }

    @Test
    void doesNotPropagateInvalidationFailure() {
        doThrow(new IllegalStateException("DB unavailable"))
                .when(invalidationService)
                .deleteCachedRecommendations(55L);

        assertDoesNotThrow(() -> listener.onUserChanged(
                new UserSearchIndexChangedEvent(55L)
        ));

        verifyNoInteractions(emptyCacheRepository);
    }
}