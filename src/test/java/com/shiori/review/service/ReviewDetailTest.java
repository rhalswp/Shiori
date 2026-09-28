package com.shiori.review.service;

import com.shiori.book.entity.Book;
import com.shiori.global.exception.BusinessException;
import com.shiori.review.dto.response.ReviewDetail;
import com.shiori.review.entity.Review;
import com.shiori.review.entity.ReviewStatus;
import com.shiori.review.repository.ReviewImageRepository;
import com.shiori.review.repository.ReviewRepository;
import com.shiori.user.entity.User;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ReviewDetailTest {

    private static final Long REVIEW_ID = 10L;
    private static final Long AUTHOR_ID = 1L;

    @Mock
    private ReviewRepository reviewRepository;

    @Mock
    private ReviewImageRepository imageRepository;

    @InjectMocks
    private ReviewDetailService reviewDetailService;

    @Test
    void returnsPublishedReviewForGuest() {
        User author = mock(User.class);
        Book book = mock(Book.class);
        Review review = mock(Review.class);

        OffsetDateTime publishedAt =
                OffsetDateTime.now();
        OffsetDateTime updatedAt =
                publishedAt.plusMinutes(1);

        when(reviewRepository.findById(REVIEW_ID))
                .thenReturn(Optional.of(review));

        when(review.getDeletedAt()).thenReturn(null);
        when(review.getStatus())
                .thenReturn(ReviewStatus.PUBLISHED);
        when(review.getUser()).thenReturn(author);
        when(review.getBook()).thenReturn(book);
        when(review.getEmotions()).thenReturn(Set.of());
        when(review.getHashtags()).thenReturn(Set.of());

        when(review.getId()).thenReturn(REVIEW_ID);
        when(review.getTitle()).thenReturn("리뷰 제목");
        when(review.getContent()).thenReturn("리뷰 본문");
        when(review.getRating()).thenReturn((short) 8);
        when(review.getLikeCount()).thenReturn(3);
        when(review.getCommentCount()).thenReturn(2);
        when(review.getBookmarkCount()).thenReturn(1);
        when(review.getPublishedAt()).thenReturn(publishedAt);
        when(review.getUpdatedAt()).thenReturn(updatedAt);

        when(author.getId()).thenReturn(AUTHOR_ID);
        when(author.getDeletedAt()).thenReturn(null);
        when(author.getNickname()).thenReturn("reviewer");
        when(author.getProfileImageUrl())
                .thenReturn("profile.jpg");

        when(book.getId()).thenReturn(20L);
        when(book.getTitle()).thenReturn("도서 제목");
        when(book.getAuthor()).thenReturn("도서 저자");
        when(book.getThumbnailUrl())
                .thenReturn("book.jpg");

        when(imageRepository
                .findByReview_IdOrderByDisplayOrderAscIdAsc(
                        REVIEW_ID
                ))
                .thenReturn(List.of());

        ReviewDetail result =
                reviewDetailService.getDetail(
                        REVIEW_ID,
                        null
                );

        assertEquals(REVIEW_ID, result.id());
        assertEquals("리뷰 제목", result.title());
        assertEquals("리뷰 본문", result.content());
        assertEquals((short) 8, result.rating());
        assertEquals(
                ReviewStatus.PUBLISHED,
                result.status()
        );
        assertEquals(20L, result.book().id());
        assertEquals(AUTHOR_ID, result.author().id());
        assertEquals(List.of(), result.images());
        assertEquals(3, result.likeCount());
        assertEquals(2, result.commentCount());
        assertEquals(1, result.bookmarkCount());
        assertFalse(result.isMine());
        assertEquals(
                publishedAt,
                result.publishedAt()
        );
        assertEquals(
                updatedAt,
                result.updatedAt()
        );
    }

    @Test
    void rejectsGuestDraftAccess() {
        User author = mock(User.class);
        Review review = mock(Review.class);

        when(reviewRepository.findById(REVIEW_ID))
                .thenReturn(Optional.of(review));
        when(review.getDeletedAt()).thenReturn(null);
        when(review.getStatus())
                .thenReturn(ReviewStatus.DRAFT);
        when(review.getUser()).thenReturn(author);

        assertThrows(
                BusinessException.class,
                () -> reviewDetailService.getDetail(
                        REVIEW_ID,
                        null
                )
        );
    }

    @Test
    void rejectsOtherUsersDraftAccess() {
        User author = mock(User.class);
        Review review = mock(Review.class);

        when(reviewRepository.findById(REVIEW_ID))
                .thenReturn(Optional.of(review));
        when(review.getDeletedAt()).thenReturn(null);
        when(review.getStatus())
                .thenReturn(ReviewStatus.DRAFT);
        when(review.getUser()).thenReturn(author);

        when(author.getId()).thenReturn(AUTHOR_ID);
        when(author.getDeletedAt()).thenReturn(null);

        assertThrows(
                BusinessException.class,
                () -> reviewDetailService.getDetail(
                        REVIEW_ID,
                        99L
                )
        );
    }

    @Test
    void rejectsDeletedReview() {
        Review review = mock(Review.class);

        when(reviewRepository.findById(REVIEW_ID))
                .thenReturn(Optional.of(review));
        when(review.getDeletedAt())
                .thenReturn(OffsetDateTime.now());

        assertThrows(
                BusinessException.class,
                () -> reviewDetailService.getDetail(
                        REVIEW_ID,
                        AUTHOR_ID
                )
        );
    }
}