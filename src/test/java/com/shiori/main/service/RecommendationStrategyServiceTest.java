package com.shiori.main.service;

import com.shiori.book.entity.ShelfStatus;
import com.shiori.book.repository.UserBookRepository;
import com.shiori.main.entity.RecommendationStrategy;
import com.shiori.main.repository.RecommendationProfileRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RecommendationStrategyServiceTest {

    @Mock
    private UserBookRepository userBookRepository;

    @Mock
    private RecommendationProfileRepository profileRepository;

    @InjectMocks
    private RecommendationStrategyService service;

    @Test
    void usesPreferenceWhenReadCountIsTwo() {
        Long userId = 7L;
        stubPreferences(userId);

        when(userBookRepository.countByUser_IdAndShelfStatus(
                userId, ShelfStatus.READ
        )).thenReturn(2L);

        assertEquals(
                Optional.of(RecommendationStrategy.PREFERENCE),
                service.resolve(userId)
        );
    }

    @Test
    void usesPersonalWhenReadCountIsThree() {
        Long userId = 7L;
        stubPreferences(userId);

        when(userBookRepository.countByUser_IdAndShelfStatus(
                userId, ShelfStatus.READ
        )).thenReturn(3L);

        assertEquals(
                Optional.of(RecommendationStrategy.PERSONAL),
                service.resolve(userId)
        );
    }

    @Test
    void returnsEmptyWhenPreferredGenresAreMissing() {
        Long userId = 7L;

        when(profileRepository.findPreferredGenreIds(userId))
                .thenReturn(List.of());
        when(profileRepository.findPreferredEmotionIds(userId))
                .thenReturn(List.of(2L));

        assertTrue(service.resolve(userId).isEmpty());
        verifyNoInteractions(userBookRepository);
    }

    @Test
    void returnsEmptyWhenPreferredEmotionsAreMissing() {
        Long userId = 7L;

        when(profileRepository.findPreferredGenreIds(userId))
                .thenReturn(List.of(1L));
        when(profileRepository.findPreferredEmotionIds(userId))
                .thenReturn(List.of());

        assertTrue(service.resolve(userId).isEmpty());
        verifyNoInteractions(userBookRepository);
    }

    @Test
    void returnsEmptyWhenBothPreferencesAreMissing() {
        Long userId = 7L;

        when(profileRepository.findPreferredGenreIds(userId))
                .thenReturn(List.of());
        when(profileRepository.findPreferredEmotionIds(userId))
                .thenReturn(List.of());

        assertTrue(service.resolve(userId).isEmpty());
        verifyNoInteractions(userBookRepository);
    }

    private void stubPreferences(Long userId) {
        when(profileRepository.findPreferredGenreIds(userId))
                .thenReturn(List.of(1L));
        when(profileRepository.findPreferredEmotionIds(userId))
                .thenReturn(List.of(2L));
    }
}