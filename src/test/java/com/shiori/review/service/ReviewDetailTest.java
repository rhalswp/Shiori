package com.shiori.review.service;

import com.shiori.global.exception.BusinessException;
import com.shiori.review.dto.response.ReviewDetail;
import com.shiori.review.entity.Review;
import com.shiori.review.entity.ReviewStatus;
import com.shiori.review.repository.ReviewBookmarkRepository;
import com.shiori.review.repository.ReviewImageRepository;
import com.shiori.review.repository.ReviewLikeRepository;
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
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ReviewDetailTest {

    private static final Long REVIEW_ID = 10L;
    private static final Long AUTHOR_ID = 1L;
    private static final Long VIEWER_ID = 2L;

    @Mock
    private ReviewRepository reviewRepository;

    @Mock
    private ReviewImageRepository imageRepository;

    @Mock
    private ReviewLikeRepository likeRepository;

    @Mock
    private ReviewBookmarkRepository bookmarkRepository;

    @InjectMocks
    private ReviewDetailService reviewDetailService;

    @Test
    void returnsPublishedReviewForGuest() {
        mockPublishedReview();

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
        assertEquals(AUTHOR_ID, result.author().id());
        assertEquals(List.of(), result.images());
        assertEquals(3, result.likeCount());
        assertEquals(2, result.commentCount());
        assertEquals(1, result.bookmarkCount());
        assertFalse(result.isLiked());
        assertFalse(result.isBookmarked());
        assertFalse(result.isMine());

        verifyNoInteractions(
                likeRepository,
                bookmarkRepository
        );
    }

    @Test
    void returnsViewerReactions() {
        mockPublishedReview();

        when(likeRepository.existsByUserIdAndReviewId(
                VIEWER_ID,
                REVIEW_ID
        )).thenReturn(true);

        when(bookmarkRepository.existsByUserIdAndReviewId(
                VIEWER_ID,
                REVIEW_ID
        )).thenReturn(true);

        ReviewDetail result =
                reviewDetailService.getDetail(
                        REVIEW_ID,
                        VIEWER_ID
                );

        assertTrue(result.isLiked());
        assertTrue(result.isBookmarked());
        assertFalse(result.isMine());

        verify(likeRepository)
                .existsByUserIdAndReviewId(
                        VIEWER_ID,
                        REVIEW_ID
                );

        verify(bookmarkRepository)
                .existsByUserIdAndReviewId(
                        VIEWER_ID,
                        REVIEW_ID
                );
    }

    @Test
    void returnsOwnDraft() {
        User author = mock(User.class);
        Review review = mock(Review.class);

        when(reviewRepository.findById(REVIEW_ID))
                .thenReturn(Optional.of(review));

        when(review.getDeletedAt()).thenReturn(null);
        when(review.getStatus())
                .thenReturn(ReviewStatus.DRAFT);
        when(review.getUser()).thenReturn(author);
        when(review.getBook()).thenReturn(null);
        when(review.getEmotions()).thenReturn(Set.of());
        when(review.getHashtags()).thenReturn(Set.of());

        when(review.getId()).thenReturn(REVIEW_ID);
        when(review.getTitle()).thenReturn("임시글 제목");
        when(review.getContent()).thenReturn("임시글 본문");

        when(author.getId()).thenReturn(AUTHOR_ID);
        when(author.getDeletedAt()).thenReturn(null);
        when(author.getNickname()).thenReturn("reviewer");
        when(author.getProfileImageUrl())
                .thenReturn("profile.jpg");

        when(imageRepository
                .findByReview_IdOrderByDisplayOrderAscIdAsc(
                        REVIEW_ID
                ))
                .thenReturn(List.of());

        ReviewDetail result =
                reviewDetailService.getDetail(
                        REVIEW_ID,
                        AUTHOR_ID
                );

        assertEquals(REVIEW_ID, result.id());
        assertEquals("임시글 제목", result.title());
        assertEquals("임시글 본문", result.content());
        assertEquals(ReviewStatus.DRAFT, result.status());
        assertTrue(result.isMine());
        assertFalse(result.isLiked());
        assertFalse(result.isBookmarked());

        verifyNoInteractions(
                likeRepository,
                bookmarkRepository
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

        verifyNoInteractions(
                imageRepository,
                likeRepository,
                bookmarkRepository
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
                        VIEWER_ID
                )
        );

        verifyNoInteractions(
                imageRepository,
                likeRepository,
                bookmarkRepository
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
                        VIEWER_ID
                )
        );

        verifyNoInteractions(
                imageRepository,
                likeRepository,
                bookmarkRepository
        );
    }

    private Review mockPublishedReview() {
        User author = mock(User.class);
        Review review = mock(Review.class);

        OffsetDateTime publishedAt =
                OffsetDateTime.now();

        when(reviewRepository.findById(REVIEW_ID))
                .thenReturn(Optional.of(review));

        when(review.getDeletedAt()).thenReturn(null);
        when(review.getStatus())
                .thenReturn(ReviewStatus.PUBLISHED);
        when(review.getUser()).thenReturn(author);
        when(review.getBook()).thenReturn(null);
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

        when(author.getId()).thenReturn(AUTHOR_ID);
        when(author.getDeletedAt()).thenReturn(null);
        when(author.getNickname()).thenReturn("reviewer");
        when(author.getProfileImageUrl())
                .thenReturn("profile.jpg");

        when(imageRepository
                .findByReview_IdOrderByDisplayOrderAscIdAsc(
                        REVIEW_ID
                ))
                .thenReturn(List.of());

        return review;
    }
}