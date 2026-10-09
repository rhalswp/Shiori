package com.shiori.main.event;

import com.shiori.main.service.RecommendationInvalidationService;
import com.shiori.user.event.UserPreferencesChangedEvent;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import com.shiori.book.event.BookReadCompletedEvent;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class RecommendationCacheInvalidationListenerTest {

    @Mock
    private RecommendationInvalidationService invalidationService;

    @InjectMocks
    private RecommendationCacheInvalidationListener listener;

    @Test
    void marksRefreshNeededForPreferenceChange() {
        listener.onPreferencesChanged(new UserPreferencesChangedEvent(44L));

        verify(invalidationService).markRefreshNeeded(44L);
    }

    @Test
    void doesNotPropagateInvalidationFailure() {
        doThrow(new IllegalStateException("Redis unavailable"))
                .when(invalidationService)
                .markRefreshNeeded(55L);

        assertDoesNotThrow(() -> listener.onPreferencesChanged(
                new UserPreferencesChangedEvent(55L)
        ));

    }

    @Test
    void checksRecommendationWhenBookReadCompletes() {
        listener.onBookReadCompleted(new BookReadCompletedEvent(7L, 10L));

        verify(invalidationService).markRefreshNeededIfCurrentBook(7L, 10L);
    }

    @Test
    void doesNotPropagateBookReadInvalidationFailure() {
        doThrow(new IllegalStateException("DB unavailable"))
                .when(invalidationService)
                .markRefreshNeededIfCurrentBook(7L, 10L);

        assertDoesNotThrow(() -> listener.onBookReadCompleted(
                new BookReadCompletedEvent(7L, 10L)
        ));
    }
}
