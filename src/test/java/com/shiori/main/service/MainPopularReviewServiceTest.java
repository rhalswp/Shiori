package com.shiori.main.service;

import com.shiori.book.entity.Book;
import com.shiori.main.dto.response.PopularReviewsResponse;
import com.shiori.main.repository.MainPopularReviewRepository;
import com.shiori.review.entity.Review;
import com.shiori.review.entity.ReviewStatus;
import com.shiori.user.entity.User;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.stream.LongStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MainPopularReviewServiceTest {

    @Mock
    private MainPopularReviewRepository repository;

    @InjectMocks
    private MainPopularReviewService service;

    @Test
    void selectsTenUniqueReviewsAndPreservesShuffledOrder() {
        List<Long> candidates = LongStream.rangeClosed(1, 30)
                .boxed()
                .toList();
        when(repository.findTopCandidates(any(), any()))
                .thenReturn(candidates);

        when(repository.findByIdInAndStatusAndDeletedAtIsNull(
                anyCollection(), eq(ReviewStatus.PUBLISHED)
        )).thenAnswer(invocation -> {
            Collection<Long> ids = invocation.getArgument(0);
            List<Review> reviews = new ArrayList<>();

            for (Long id : ids) {
                Review review = mock(Review.class);
                when(review.getId()).thenReturn(id);
                reviews.add(review);
            }

            Collections.reverse(reviews);
            return reviews;
        });

        List<Review> result = service.getPopularReviews();

        @SuppressWarnings("unchecked")
        ArgumentCaptor<Collection<Long>> idsCaptor =
                ArgumentCaptor.forClass(Collection.class);
        verify(repository).findByIdInAndStatusAndDeletedAtIsNull(
                idsCaptor.capture(),
                eq(ReviewStatus.PUBLISHED)
        );

        List<Long> selectedIds = new ArrayList<>(idsCaptor.getValue());
        List<Long> resultIds = result.stream()
                .map(Review::getId)
                .toList();

        assertEquals(10, resultIds.size());
        assertEquals(10, new HashSet<>(resultIds).size());
        assertTrue(candidates.containsAll(resultIds));
        assertEquals(selectedIds, resultIds);

        ArgumentCaptor<OffsetDateTime> sinceCaptor =
                ArgumentCaptor.forClass(OffsetDateTime.class);
        ArgumentCaptor<OffsetDateTime> nowCaptor =
                ArgumentCaptor.forClass(OffsetDateTime.class);
        verify(repository).findTopCandidates(
                sinceCaptor.capture(),
                nowCaptor.capture()
        );
        assertEquals(sinceCaptor.getValue().plusDays(7), nowCaptor.getValue());
    }

    @Test
    void usesBookThumbnailWhenReviewHasNoThumbnail() {
        Review review = mock(Review.class);
        Book book = mock(Book.class);
        User author = mock(User.class);
        OffsetDateTime publishedAt =
                OffsetDateTime.parse("2026-09-26T10:00:00+09:00");

        when(repository.findTopCandidates(any(), any()))
                .thenReturn(List.of(501L));
        when(repository.findByIdInAndStatusAndDeletedAtIsNull(
                anyCollection(), eq(ReviewStatus.PUBLISHED)
        ))
                .thenReturn(List.of(review));

        when(review.getId()).thenReturn(501L);
        when(review.getTitle()).thenReturn("인생을 바꾼 책");
        when(review.getBook()).thenReturn(book);
        when(review.getUser()).thenReturn(author);
        when(review.getPublishedAt()).thenReturn(publishedAt);

        when(book.getId()).thenReturn(101L);
        when(book.getTitle()).thenReturn("데미안");
        when(book.getThumbnailUrl())
                .thenReturn("https://example.com/book-cover.jpg");

        when(author.getId()).thenReturn(42L);
        when(author.getNickname()).thenReturn("Shiori_001");

        PopularReviewsResponse response =
                service.getPopularReviewsResponse();

        assertEquals(1, response.reviews().size());
        assertEquals(501L, response.reviews().getFirst().id());
        assertEquals(
                "https://example.com/book-cover.jpg",
                response.reviews().getFirst().thumbnailUrl()
        );
        assertEquals(
                "데미안",
                response.reviews().getFirst().book().title()
        );
        assertEquals(
                "Shiori_001",
                response.reviews().getFirst().author().nickname()
        );
    }
}
