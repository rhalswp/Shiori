package com.shiori.main.service;

import com.shiori.book.repository.BookRepository;
import com.shiori.main.repository.DailyRecommendedBookRepository;
import com.shiori.main.repository.MainRecommendedBookRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.LongStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.shiori.book.entity.Book;
import com.shiori.main.dto.response.RecommendedBookResponse;
import com.shiori.main.dto.response.RecommendedBooksResponse;
import static org.mockito.Mockito.mock;

@ExtendWith(MockitoExtension.class)
class MainRecommendedBookServiceTest {

    @Mock
    private MainRecommendedBookRepository bookRepository;

    @Mock
    private DailyRecommendedBookRepository dailyRepository;

    @Mock
    private BookRepository detailRepository;

    @InjectMocks
    private MainRecommendedBookService service;

    @Test
    void reusesTodaySelectionInSavedOrder() {
        LocalDate today = LocalDate.now(ZoneId.of("Asia/Seoul"));
        List<Long> saved = List.of(4L, 2L, 8L, 1L);

        when(dailyRepository.find(today))
                .thenReturn(Optional.of(saved));

        assertEquals(saved, service.getTodayBookIds());

        verifyNoInteractions(bookRepository, detailRepository);
        verify(dailyRepository, never())
                .saveIfAbsent(any(LocalDate.class), anyList());
    }

    @Test
    void excludesPreviousSevenDaysAndSelectsFourDistinctBooks() {
        LocalDate today = LocalDate.now(ZoneId.of("Asia/Seoul"));

        when(dailyRepository.find(today))
                .thenReturn(Optional.empty());

        for (int daysAgo = 1; daysAgo <= 7; daysAgo++) {
            when(dailyRepository.find(today.minusDays(daysAgo)))
                    .thenReturn(Optional.of(List.of((long) daysAgo)));
        }

        when(bookRepository.findEligibleBookIds())
                .thenReturn(LongStream.rangeClosed(1, 12).boxed().toList());

        when(dailyRepository.saveIfAbsent(eq(today), anyList()))
                .thenAnswer(invocation -> invocation.getArgument(1));

        List<Long> selected = service.getTodayBookIds();

        assertEquals(4, selected.size());
        assertEquals(4, new HashSet<>(selected).size());
        assertTrue(Set.of(8L, 9L, 10L, 11L, 12L).containsAll(selected));

        verify(dailyRepository, never()).find(today.minusDays(8));
    }

    @Test
    void returnsAvailableBooksWhenFewerThanFourRemain() {
        LocalDate today = LocalDate.now(ZoneId.of("Asia/Seoul"));

        when(dailyRepository.find(any(LocalDate.class)))
                .thenReturn(Optional.empty());
        when(bookRepository.findEligibleBookIds())
                .thenReturn(List.of(10L, 20L));
        when(dailyRepository.saveIfAbsent(eq(today), anyList()))
                .thenAnswer(invocation -> invocation.getArgument(1));

        List<Long> selected = service.getTodayBookIds();

        assertEquals(2, selected.size());
        assertEquals(Set.of(10L, 20L), new HashSet<>(selected));
    }

    @Test
    void preservesSelectedOrderWhenDatabaseReturnsDifferentOrder() {
        LocalDate today = LocalDate.now(ZoneId.of("Asia/Seoul"));
        List<Long> selectedIds = List.of(20L, 10L);

        Book first = mock(Book.class);
        Book second = mock(Book.class);

        when(first.getId()).thenReturn(10L);
        when(first.getTitle()).thenReturn("첫 번째 책");
        when(first.getAuthor()).thenReturn("첫 번째 작가");
        when(first.getThumbnailUrl()).thenReturn("https://example.com/10.jpg");

        when(second.getId()).thenReturn(20L);
        when(second.getTitle()).thenReturn("두 번째 책");
        when(second.getAuthor()).thenReturn("두 번째 작가");
        when(second.getThumbnailUrl()).thenReturn("https://example.com/20.jpg");

        when(dailyRepository.find(today))
                .thenReturn(Optional.of(selectedIds));
        when(detailRepository.findAllById(selectedIds))
                .thenReturn(List.of(first, second));

        RecommendedBooksResponse response = service.getTodayBooks();

        assertEquals(List.of(
                new RecommendedBookResponse(
                        20L,
                        "두 번째 책",
                        "두 번째 작가",
                        "https://example.com/20.jpg"
                ),
                new RecommendedBookResponse(
                        10L,
                        "첫 번째 책",
                        "첫 번째 작가",
                        "https://example.com/10.jpg"
                )
        ), response.books());

        assertEquals(today, response.generatedDate());
    }

    @Test
    void returnsEmptyResponseWithoutQueryingBooks() {
        LocalDate today = LocalDate.now(ZoneId.of("Asia/Seoul"));

        when(dailyRepository.find(today))
                .thenReturn(Optional.of(List.of()));

        RecommendedBooksResponse response = service.getTodayBooks();

        assertEquals(today, response.generatedDate());
        assertTrue(response.books().isEmpty());

        verifyNoInteractions(bookRepository, detailRepository);
    }
}