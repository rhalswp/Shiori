package com.shiori.main.service;

import com.shiori.book.entity.Book;
import com.shiori.book.repository.BookRepository;
import com.shiori.emotion.repository.EmotionRepository;
import com.shiori.genre.repository.GenreRepository;
import com.shiori.main.repository.MainBestBookRepository;
import com.shiori.main.repository.MainHeroBookRepository;
import com.shiori.main.repository.MainHeroCommonSnapshot;
import com.shiori.main.repository.MainHeroDailySelectionRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MainHeroServiceTest {

    @Mock private MainHeroBookRepository heroBookRepository;
    @Mock private MainHeroDailySelectionRepository dailySelectionRepository;
    @Mock private MainBestBookRepository bestBookRepository;
    @Mock private BookRepository bookRepository;
    @Mock private EmotionRepository emotionRepository;
    @Mock private GenreRepository genreRepository;

    @InjectMocks
    private MainHeroService service;

    @Test
    void selectsDifferentBooksForCommonCards() {
        Book first = mock(Book.class);
        Book second = mock(Book.class);
        Book third = mock(Book.class);

        when(first.getId()).thenReturn(1L);
        when(second.getId()).thenReturn(2L);
        when(third.getId()).thenReturn(3L);

        when(heroBookRepository.findRecentlyReadCandidates(any(), any()))
                .thenReturn(List.of(first));
        when(dailySelectionRepository.find(eq("emotion"), any(LocalDate.class)))
                .thenReturn(Optional.of(5L));
        when(dailySelectionRepository.find(eq("genre"), any(LocalDate.class)))
                .thenReturn(Optional.of(9L));
        when(bestBookRepository.findTop10ByEmotionId(5L))
                .thenReturn(List.of(first, second));
        when(bestBookRepository.findTop10ByGenreId(9L))
                .thenReturn(List.of(first, second, third));

        MainHeroCommonSelection selection = service.selectCommonBooks();

        assertEquals(1L, selection.recentlyRead().orElseThrow().getId());
        assertEquals(2L, selection.emotion().orElseThrow().book().getId());
        assertEquals(3L, selection.genre().orElseThrow().book().getId());
    }

    @Test
    void reusesSavedDailySnapshot() {
        Book recent = mock(Book.class);
        Book emotionBook = mock(Book.class);
        Book genreBook = mock(Book.class);

        MainHeroCommonSnapshot snapshot =
                new MainHeroCommonSnapshot(1L, 5L, 2L, 9L, 3L);

        when(dailySelectionRepository.findCommonSnapshot(any(LocalDate.class)))
                .thenReturn(Optional.of(snapshot));
        when(bookRepository.findById(1L)).thenReturn(Optional.of(recent));
        when(bookRepository.findById(2L)).thenReturn(Optional.of(emotionBook));
        when(bookRepository.findById(3L)).thenReturn(Optional.of(genreBook));

        MainHeroCommonSelection selection = service.getDailyCommonBooks();

        assertSame(recent, selection.recentlyRead().orElseThrow());
        assertSame(emotionBook, selection.emotion().orElseThrow().book());
        assertSame(genreBook, selection.genre().orElseThrow().book());
        verifyNoInteractions(heroBookRepository, bestBookRepository);
    }
}