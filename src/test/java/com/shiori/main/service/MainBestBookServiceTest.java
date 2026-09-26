package com.shiori.main.service;

import com.shiori.book.entity.Book;
import com.shiori.main.repository.MainBestBookRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MainBestBookServiceTest {

    @Mock
    private MainBestBookRepository bestBookRepository;

    @InjectMocks
    private MainBestBookService service;

    @Test
    void returnsBooksInRepositoryOrderWithTenPointAverage() {
        Book first = org.mockito.Mockito.mock(Book.class);
        Book second = org.mockito.Mockito.mock(Book.class);

        when(first.getId()).thenReturn(2L);
        when(first.getRatingSum()).thenReturn(15);
        when(first.getRatingCount()).thenReturn(2);
        when(second.getId()).thenReturn(1L);
        when(bestBookRepository.findTop10ByGenreId(9L))
                .thenReturn(List.of(first, second));

        var response = service.getByGenre(9L);

        assertEquals(
                List.of(2L, 1L),
                response.books().stream().map(book -> book.id()).toList()
        );
        assertEquals(new BigDecimal("7.50"), response.books().get(0).averageRating());
        assertEquals(BigDecimal.ZERO, response.books().get(1).averageRating());
        verify(bestBookRepository).findTop10ByGenreId(9L);
    }

    @Test
    void returnsEmptyListWhenNoBooksMatchEmotion() {
        when(bestBookRepository.findTop10ByEmotionId(1L))
                .thenReturn(List.of());

        var response = service.getByEmotion(1L);

        assertTrue(response.books().isEmpty());
        verify(bestBookRepository).findTop10ByEmotionId(1L);
    }
}