package com.shiori.main.service;

import com.shiori.book.entity.Book;
import com.shiori.main.repository.MainCurationRepository;
import com.shiori.review.entity.Review;
import com.shiori.review.entity.ReviewStatus;
import com.shiori.user.entity.User;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageRequest;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MainCurationServiceTest {

    @Mock
    private MainCurationRepository repository;

    @InjectMocks
    private MainCurationService service;

    @Test
    void mapsGenreReviewAndUsesBookThumbnailAsFallback() {
        Review review = mock(Review.class);
        Book book = mock(Book.class);
        User author = mock(User.class);
        PageRequest firstTen = PageRequest.of(0, 10);

        when(repository.findLatestByGenre(
                9L, ReviewStatus.PUBLISHED, firstTen
        )).thenReturn(List.of(review));
        when(review.getId()).thenReturn(501L);
        when(review.getTitle()).thenReturn("인생을 바꾼 책");
        when(review.getBook()).thenReturn(book);
        when(review.getUser()).thenReturn(author);
        when(book.getId()).thenReturn(101L);
        when(book.getTitle()).thenReturn("데미안");
        when(book.getThumbnailUrl())
                .thenReturn("https://example.com/cover.jpg");
        when(author.getId()).thenReturn(42L);
        when(author.getNickname()).thenReturn("Shiori_001");

        var response = service.getByGenre(9L);

        assertEquals(1, response.reviews().size());
        assertEquals(501L, response.reviews().getFirst().id());
        assertEquals(
                "https://example.com/cover.jpg",
                response.reviews().getFirst().thumbnailUrl()
        );
        assertEquals(
                "데미안",
                response.reviews().getFirst().book().title()
        );
        verify(repository).findLatestByGenre(
                9L, ReviewStatus.PUBLISHED, firstTen
        );
    }

    @Test
    void returnsEmptyListWhenNoEmotionReviewsMatch() {
        PageRequest firstTen = PageRequest.of(0, 10);
        when(repository.findLatestByEmotion(
                1L, ReviewStatus.PUBLISHED, firstTen
        )).thenReturn(List.of());

        var response = service.getByEmotion(1L);

        assertTrue(response.reviews().isEmpty());
        verify(repository).findLatestByEmotion(
                1L, ReviewStatus.PUBLISHED, firstTen
        );
    }
}