package com.shiori.review.service;

import com.shiori.book.entity.Book;
import com.shiori.global.exception.BusinessException;
import com.shiori.global.exception.ErrorCode;
import com.shiori.review.dto.response.UserReviewListResponse;
import com.shiori.review.entity.Hashtag;
import com.shiori.review.entity.Review;
import com.shiori.review.entity.ReviewStatus;
import com.shiori.review.repository.ReviewBookmarkRepository;
import com.shiori.review.repository.ReviewLikeRepository;
import com.shiori.review.repository.ReviewRepository;
import com.shiori.user.entity.User;
import com.shiori.user.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UserReviewQueryServiceTest {

    private static final Long AUTHOR_ID = 10L;
    private static final Long VIEWER_ID = 20L;
    private static final Long REVIEW_ID = 30L;

    @Mock
    private UserRepository userRepository;

    @Mock
    private ReviewRepository reviewRepository;

    @Mock
    private ReviewLikeRepository likeRepository;

    @Mock
    private ReviewBookmarkRepository bookmarkRepository;

    private UserReviewQueryService service;

    @BeforeEach
    void setUp() {
        service = new UserReviewQueryService(
                userRepository,
                reviewRepository,
                likeRepository,
                bookmarkRepository
        );
    }

    @Test
    void returnsGuestReviews() {
        User author = mock(User.class);
        Review review = createReview(author);

        when(userRepository.findByIdAndDeletedAtIsNull(AUTHOR_ID))
                .thenReturn(Optional.of(author));

        PageRequest pageable = PageRequest.of(0, 4);

        when(reviewRepository.findPublishedReviewsByUserId(
                AUTHOR_ID,
                ReviewStatus.PUBLISHED,
                pageable
        )).thenReturn(
                new PageImpl<>(
                        List.of(review),
                        pageable,
                        1
                )
        );

        when(reviewRepository.findAllWithDetailsByIdIn(
                List.of(REVIEW_ID)
        )).thenReturn(List.of(review));

        UserReviewListResponse result =
                service.getReviews(
                        AUTHOR_ID,
                        null,
                        0,
                        4
                );

        assertEquals(1, result.content().size());
        assertEquals(REVIEW_ID, result.content().getFirst().id());
        assertEquals(
                "태그가 포함된 리뷰 본문",
                result.content().getFirst().summary()
        );
        assertFalse(result.content().getFirst().isLiked());
        assertFalse(result.content().getFirst().isBookmarked());
        assertEquals(0, result.page());
        assertEquals(4, result.size());
        assertEquals(1L, result.totalElements());
        assertTrue(result.first());
        assertTrue(result.last());

        verify(
                likeRepository,
                never()
        ).findReviewIdsByUserIdAndReviewIdIn(
                VIEWER_ID,
                List.of(REVIEW_ID)
        );

        verify(
                bookmarkRepository,
                never()
        ).findReviewIdsByUserIdAndReviewIdIn(
                VIEWER_ID,
                List.of(REVIEW_ID)
        );
    }

    @Test
    void returnsViewerReactions() {
        User author = mock(User.class);
        Review review = createReview(author);

        when(userRepository.findByIdAndDeletedAtIsNull(AUTHOR_ID))
                .thenReturn(Optional.of(author));

        PageRequest pageable = PageRequest.of(0, 4);

        when(reviewRepository.findPublishedReviewsByUserId(
                AUTHOR_ID,
                ReviewStatus.PUBLISHED,
                pageable
        )).thenReturn(
                new PageImpl<>(
                        List.of(review),
                        pageable,
                        1
                )
        );

        when(reviewRepository.findAllWithDetailsByIdIn(
                List.of(REVIEW_ID)
        )).thenReturn(List.of(review));

        when(likeRepository.findReviewIdsByUserIdAndReviewIdIn(
                VIEWER_ID,
                List.of(REVIEW_ID)
        )).thenReturn(List.of(REVIEW_ID));

        when(bookmarkRepository.findReviewIdsByUserIdAndReviewIdIn(
                VIEWER_ID,
                List.of(REVIEW_ID)
        )).thenReturn(List.of(REVIEW_ID));

        UserReviewListResponse result =
                service.getReviews(
                        AUTHOR_ID,
                        VIEWER_ID,
                        0,
                        4
                );

        assertTrue(result.content().getFirst().isLiked());
        assertTrue(result.content().getFirst().isBookmarked());

        verify(likeRepository)
                .findReviewIdsByUserIdAndReviewIdIn(
                        VIEWER_ID,
                        List.of(REVIEW_ID)
                );

        verify(bookmarkRepository)
                .findReviewIdsByUserIdAndReviewIdIn(
                        VIEWER_ID,
                        List.of(REVIEW_ID)
                );
    }

    @Test
    void rejectsMissingUser() {
        when(userRepository.findByIdAndDeletedAtIsNull(AUTHOR_ID))
                .thenReturn(Optional.empty());

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> service.getReviews(
                        AUTHOR_ID,
                        null,
                        0,
                        4
                )
        );

        assertEquals(
                ErrorCode.USER_NOT_FOUND,
                exception.getErrorCode()
        );
    }

    private Review createReview(User author) {
        Review review = mock(Review.class);
        Book book = mock(Book.class);
        Hashtag hashtag = mock(Hashtag.class);

        OffsetDateTime publishedAt = OffsetDateTime.of(
                2026,
                9,
                29,
                12,
                0,
                0,
                0,
                ZoneOffset.UTC
        );

        when(review.getId()).thenReturn(REVIEW_ID);
        when(review.getTitle()).thenReturn("리뷰 제목");
        when(review.getContent())
                .thenReturn("<p>태그가 포함된 리뷰 본문</p>");
        when(review.getRating()).thenReturn((short) 8);
        when(review.getThumbnailUrl()).thenReturn(null);
        when(review.getBook()).thenReturn(book);
        when(review.getUser()).thenReturn(author);
        when(review.getEmotions()).thenReturn(Set.of());
        when(review.getHashtags()).thenReturn(Set.of(hashtag));
        when(review.getLikeCount()).thenReturn(3);
        when(review.getCommentCount()).thenReturn(2);
        when(review.getBookmarkCount()).thenReturn(1);
        when(review.getPublishedAt()).thenReturn(publishedAt);

        when(book.getId()).thenReturn(40L);
        when(book.getTitle()).thenReturn("데미안");
        when(book.getAuthor()).thenReturn("헤르만 헤세");
        when(book.getThumbnailUrl())
                .thenReturn("https://example.com/book.jpg");

        when(author.getId()).thenReturn(AUTHOR_ID);
        when(author.getNickname()).thenReturn("작성자");
        when(author.getProfileImageUrl())
                .thenReturn("https://example.com/profile.jpg");

        when(hashtag.getId()).thenReturn(50L);
        when(hashtag.getName()).thenReturn("인생책");

        return review;
    }
}