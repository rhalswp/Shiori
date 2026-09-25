package com.shiori.book.service;

import com.shiori.book.entity.Book;
import com.shiori.book.entity.BookEmotion;
import com.shiori.book.entity.BookEmotionId;
import com.shiori.book.repository.BookEmotionRepository;
import com.shiori.emotion.entity.Emotion;
import com.shiori.review.entity.ReviewStatus;
import com.shiori.review.repository.ReviewRepository;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class BookEmotionStatsServiceTest {

    private BookEmotionRepository emotionRepository;
    private ReviewRepository reviewRepository;
    private EntityManager entityManager;
    private BookEmotionStatsService statsService;

    @BeforeEach
    void setUp() {
        emotionRepository =
                mock(BookEmotionRepository.class);
        reviewRepository =
                mock(ReviewRepository.class);
        entityManager =
                mock(EntityManager.class);

        statsService = new BookEmotionStatsService(
                emotionRepository,
                reviewRepository,
                entityManager
        );
    }

    @Test
    void updatesEmotionRatio() {
        Book book = mock(Book.class);
        BookEmotion stat = mock(BookEmotion.class);
        BookEmotionId statId =
                new BookEmotionId(5L, 7L);

        ReviewRepository.EmotionCount count =
                mock(
                        ReviewRepository.EmotionCount.class
                );

        when(book.getId()).thenReturn(5L);

        when(reviewRepository
                .countByBook_IdAndStatusAndDeletedAtIsNull(
                        5L,
                        ReviewStatus.PUBLISHED
                ))
                .thenReturn(4L);

        when(reviewRepository.countEmotions(
                5L,
                ReviewStatus.PUBLISHED
        )).thenReturn(List.of(count));

        when(count.getEmotionId())
                .thenReturn(7L);
        when(count.getSelectedCount())
                .thenReturn(3L);

        when(emotionRepository.findByBook_Id(5L))
                .thenReturn(List.of(stat));
        when(stat.getId()).thenReturn(statId);

        statsService.refresh(book);

        verify(entityManager).flush();

        verify(stat).updateFromReviews(
                3,
                4
        );

        verify(emotionRepository, never())
                .save(any(BookEmotion.class));
    }

    @Test
    void createsMissingEmotionStat() {
        Book book = mock(Book.class);
        Emotion emotion = mock(Emotion.class);

        ReviewRepository.EmotionCount count =
                mock(
                        ReviewRepository.EmotionCount.class
                );

        when(book.getId()).thenReturn(5L);

        when(reviewRepository
                .countByBook_IdAndStatusAndDeletedAtIsNull(
                        5L,
                        ReviewStatus.PUBLISHED
                ))
                .thenReturn(1L);

        when(reviewRepository.countEmotions(
                5L,
                ReviewStatus.PUBLISHED
        )).thenReturn(List.of(count));

        when(count.getEmotionId())
                .thenReturn(7L);
        when(count.getSelectedCount())
                .thenReturn(1L);

        when(emotionRepository.findByBook_Id(5L))
                .thenReturn(List.of());

        when(entityManager.getReference(
                Emotion.class,
                7L
        )).thenReturn(emotion);

        when(emotion.getId()).thenReturn(7L);

        when(emotionRepository.save(
                any(BookEmotion.class)
        )).thenAnswer(invocation ->
                invocation.getArgument(0)
        );

        statsService.refresh(book);

        ArgumentCaptor<BookEmotion> captor =
                ArgumentCaptor.forClass(
                        BookEmotion.class
                );

        verify(emotionRepository).save(
                captor.capture()
        );

        BookEmotion saved = captor.getValue();

        assertEquals(
                new BigDecimal("1.000"),
                saved.getReviewRatio()
        );
        assertEquals(
                new BigDecimal("1.000"),
                saved.getMergedScore()
        );
        assertEquals(
                1,
                saved.getReviewSample()
        );
    }
}