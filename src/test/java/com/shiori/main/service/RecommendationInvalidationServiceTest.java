package com.shiori.main.service;

import com.shiori.main.repository.RecommendationEmptyCacheRepository;
import com.shiori.main.repository.RecommendationRefreshRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.verifyNoInteractions;

import com.shiori.book.entity.Book;
import com.shiori.main.entity.UserRecommendation;
import com.shiori.main.repository.UserRecommendationRepository;
import org.springframework.data.domain.PageRequest;

import java.util.List;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RecommendationInvalidationServiceTest {

    @Mock private RecommendationRefreshRepository refreshRepository;
    @Mock private RecommendationEmptyCacheRepository emptyCacheRepository;
    @Mock private UserRecommendationRepository recommendationRepository;

    @InjectMocks
    private RecommendationInvalidationService service;

    @Test
    void marksRefreshNeededBeforeClearingEmptyCache() {
        service.markRefreshNeeded(7L);

        var order = inOrder(refreshRepository, emptyCacheRepository);
        order.verify(refreshRepository).markRefreshNeeded(7L);
        order.verify(emptyCacheRepository).clear(7L);
    }

    @Test
    void doesNotClearEmptyCacheWhenMarkingFails() {
        doThrow(new IllegalStateException("Redis unavailable"))
                .when(refreshRepository).markRefreshNeeded(7L);

        assertThrows(IllegalStateException.class,
                () -> service.markRefreshNeeded(7L));

        verifyNoInteractions(emptyCacheRepository);
    }

    @Test
    void marksRefreshWhenCurrentRecommendationIsRead() {
        Book book = mock(Book.class);
        UserRecommendation recommendation = mock(UserRecommendation.class);

        when(book.getId()).thenReturn(10L);
        when(recommendation.getBook()).thenReturn(book);
        when(recommendationRepository.findEligibleBeforeRead(
                7L, 10L, PageRequest.of(0, 1)
        )).thenReturn(List.of(recommendation));

        service.markRefreshNeededIfCurrentBook(7L, 10L);

        verify(refreshRepository).markRefreshNeeded(7L);
        verify(emptyCacheRepository).clear(7L);
    }

    @Test
    void doesNotMarkRefreshWhenAnotherBookIsRead() {
        Book book = mock(Book.class);
        UserRecommendation recommendation = mock(UserRecommendation.class);

        when(book.getId()).thenReturn(20L);
        when(recommendation.getBook()).thenReturn(book);
        when(recommendationRepository.findEligibleBeforeRead(
                7L, 10L, PageRequest.of(0, 1)
        )).thenReturn(List.of(recommendation));

        service.markRefreshNeededIfCurrentBook(7L, 10L);

        verifyNoInteractions(refreshRepository, emptyCacheRepository);
    }

    @Test
    void doesNotMarkRefreshWhenNoRecommendationExists() {
        when(recommendationRepository.findEligibleBeforeRead(
                7L, 10L, PageRequest.of(0, 1)
        )).thenReturn(List.of());

        service.markRefreshNeededIfCurrentBook(7L, 10L);

        verifyNoInteractions(refreshRepository, emptyCacheRepository);
    }
}
