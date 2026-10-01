package com.shiori.review.service;

import com.shiori.book.entity.Book;
import com.shiori.book.service.BookSelectionService;
import com.shiori.emotion.entity.Emotion;
import com.shiori.global.exception.BusinessException;
import com.shiori.notification.service.NotificationEventService;
import com.shiori.review.dto.request.ReviewWriteRequest;
import com.shiori.review.dto.response.ReviewCreateResponse;
import com.shiori.review.entity.Hashtag;
import com.shiori.review.entity.Review;
import com.shiori.review.entity.ReviewStatus;
import com.shiori.review.repository.ReviewRepository;
import com.shiori.search.service.SearchIndexTaskEnqueueService;
import com.shiori.user.entity.User;
import com.shiori.user.repository.FollowRepository;
import com.shiori.user.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;

import java.util.List;
import java.util.Set;
import java.time.OffsetDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.mockito.ArgumentMatchers.anyShort;
import static org.mockito.ArgumentMatchers.eq;

@ExtendWith(MockitoExtension.class)
class ReviewUpdateServiceTest {

    private static final Long USER_ID = 1L;
    private static final Long REVIEW_ID = 10L;
    private static final Long BOOK_ID = 20L;

    @Mock
    private ReviewRepository reviewRepository;

    @Mock
    private BookSelectionService bookSelectionService;

    @Mock
    private EmotionService emotionService;

    @Mock
    private HashtagService hashtagService;

    @Mock
    private ReviewImageReplaceService imageReplaceService;

    @Mock
    private ReviewPublishEffectsService publishEffectsService;

    @Mock
    private FollowRepository followRepository;

    @Mock
    private NotificationEventService notificationEventService;

    @Mock
    private ReviewUpdateEffectsService updateEffectsService;

    @Mock
    private SearchIndexTaskEnqueueService indexTaskService;

    @Mock
    private ApplicationEventPublisher eventPublisher;

    @Mock
    private Review review;

    @Mock
    private User user;

    @Mock
    private Book book;

    @Mock
    private Emotion previousEmotion;

    @Mock
    private Emotion updatedEmotion;

    @Mock
    private Hashtag previousHashtag;

    @Mock
    private Hashtag updatedHashtag;

    @Mock
    private UserRepository userRepository;

    private ReviewUpdateService service;

    @BeforeEach
    void setUp() {
        service = new ReviewUpdateService(
                reviewRepository,
                userRepository,
                bookSelectionService,
                emotionService,
                hashtagService,
                imageReplaceService,
                publishEffectsService,
                updateEffectsService,
                followRepository,
                notificationEventService,
                indexTaskService,
                eventPublisher
        );
        when(userRepository.findByIdForUpdate(
                USER_ID
        )).thenReturn(
                java.util.Optional.of(user)
        );

        when(user.getDeletedAt()).thenReturn(null);
    }

    @Test
    void updatesPublishedReview() {
        ReviewWriteRequest request =
                publishedRequest(BOOK_ID);

        when(reviewRepository.findByIdForUpdate(
                REVIEW_ID
        )).thenReturn(java.util.Optional.of(review));

        when(review.getUser()).thenReturn(user);
        when(user.getId()).thenReturn(USER_ID);
        when(review.getStatus())
                .thenReturn(ReviewStatus.PUBLISHED);
        when(review.getBook()).thenReturn(book);
        when(book.getId()).thenReturn(BOOK_ID);
        when(book.getThumbnailUrl())
                .thenReturn("book.jpg");
        when(review.getRating())
                .thenReturn((short) 7, (short) 9);
        when(review.getHashtags())
                .thenReturn(Set.of(previousHashtag));
        when(review.getEmotions())
                .thenReturn(Set.of(previousEmotion));
        when(previousEmotion.getId()).thenReturn(1L);
        when(updatedEmotion.getId()).thenReturn(2L);
        when(previousHashtag.getId()).thenReturn(3L);
        when(updatedHashtag.getId()).thenReturn(4L);
        when(review.getId()).thenReturn(REVIEW_ID);

        when(emotionService.resolve(
                request.emotionIds()
        )).thenReturn(Set.of(updatedEmotion));

        when(hashtagService.resolve(
                request.hashtags()
        )).thenReturn(Set.of(updatedHashtag));

        when(imageReplaceService.replace(
                USER_ID,
                review,
                request.imageIds(),
                request.thumbnailImageId()
        )).thenReturn(null);

        ReviewCreateResponse response =
                service.update(
                        USER_ID,
                        REVIEW_ID,
                        request
                );

        assertEquals(REVIEW_ID, response.id());
        assertEquals(
                ReviewStatus.PUBLISHED,
                response.status()
        );

        verify(review).updatePublished(
                request.title(),
                request.content(),
                request.rating(),
                Set.of(updatedEmotion),
                Set.of(updatedHashtag)
        );

        verify(review).changePublishedThumbnail(
                "book.jpg"
        );

        verify(updateEffectsService).apply(
                book,
                (short) 7,
                (short) 9,
                Set.of(previousHashtag),
                Set.of(updatedHashtag),
                true
        );

        verify(
                notificationEventService,
                never()
        ).createNewReviewNotification(
                anyLong(),
                anyLong(),
                anyLong()
        );
    }

    @Test
    void rejectsBookChange() {
        ReviewWriteRequest request =
                publishedRequest(99L);

        when(reviewRepository.findByIdForUpdate(
                REVIEW_ID
        )).thenReturn(java.util.Optional.of(review));

        when(review.getUser()).thenReturn(user);
        when(user.getId()).thenReturn(USER_ID);
        when(review.getStatus())
                .thenReturn(ReviewStatus.PUBLISHED);
        when(review.getBook()).thenReturn(book);
        when(book.getId()).thenReturn(BOOK_ID);

        assertThrows(
                BusinessException.class,
                () -> service.update(
                        USER_ID,
                        REVIEW_ID,
                        request
                )
        );

        verify(
                review,
                never()
        ).updatePublished(
                any(),
                any(),
                any(),
                any(),
                any()
        );
    }

    @Test
    void updatesDraft() {
        ReviewWriteRequest request =
                new ReviewWriteRequest(
                        "임시 제목",
                        "임시 본문",
                        BOOK_ID,
                        null,
                        (short) 6,
                        List.of(2L),
                        List.of("임시태그"),
                        List.of(),
                        null,
                        ReviewStatus.DRAFT
                );

        when(reviewRepository.findByIdForUpdate(
                REVIEW_ID
        )).thenReturn(java.util.Optional.of(review));

        when(review.getUser()).thenReturn(user);
        when(user.getId()).thenReturn(USER_ID);
        when(review.getStatus())
                .thenReturn(ReviewStatus.DRAFT);
        when(review.getId()).thenReturn(REVIEW_ID);
        when(review.getThumbnailUrl())
                .thenReturn("old.jpg");

        when(bookSelectionService.resolve(
                BOOK_ID
        )).thenReturn(book);

        when(book.getThumbnailUrl())
                .thenReturn("book.jpg");

        when(emotionService.resolve(
                request.emotionIds()
        )).thenReturn(Set.of(updatedEmotion));

        when(hashtagService.resolve(
                request.hashtags()
        )).thenReturn(Set.of(updatedHashtag));

        when(imageReplaceService.replace(
                USER_ID,
                review,
                request.imageIds(),
                request.thumbnailImageId()
        )).thenReturn(null);

        ReviewCreateResponse response =
                service.update(
                        USER_ID,
                        REVIEW_ID,
                        request
                );

        assertEquals(REVIEW_ID, response.id());
        assertEquals(
                ReviewStatus.DRAFT,
                response.status()
        );

        verify(review).writeDraft(
                book,
                request.title(),
                request.content(),
                request.rating(),
                Set.of(updatedEmotion),
                Set.of(updatedHashtag),
                "old.jpg"
        );

        verify(review).changeDraftThumbnail(
                "book.jpg"
        );

        verify(
                publishEffectsService,
                never()
        ).apply(
                any(),
                any(),
                anyShort(),
                any(),
                any()
        );

        verify(
                notificationEventService,
                never()
        ).createNewReviewNotification(
                anyLong(),
                anyLong(),
                anyLong()
        );
    }

    @Test
    void publishesDraft() {
        ReviewWriteRequest request =
                publishedRequest(BOOK_ID);

        when(reviewRepository.findByIdForUpdate(
                REVIEW_ID
        )).thenReturn(java.util.Optional.of(review));

        when(review.getUser()).thenReturn(user);
        when(user.getId()).thenReturn(USER_ID);
        when(review.getStatus()).thenReturn(
                ReviewStatus.DRAFT,
                ReviewStatus.PUBLISHED
        );
        when(review.getId()).thenReturn(REVIEW_ID);
        when(review.getThumbnailUrl())
                .thenReturn(null);
        when(review.getBook()).thenReturn(book);
        when(review.getRating()).thenReturn((short) 9);
        when(review.getEmotions())
                .thenReturn(Set.of(updatedEmotion));
        when(review.getHashtags())
                .thenReturn(Set.of(updatedHashtag));

        when(book.getId()).thenReturn(BOOK_ID);
        when(book.getThumbnailUrl())
                .thenReturn("book.jpg");

        when(bookSelectionService.resolve(
                BOOK_ID
        )).thenReturn(book);

        when(emotionService.resolve(
                request.emotionIds()
        )).thenReturn(Set.of(updatedEmotion));

        when(hashtagService.resolve(
                request.hashtags()
        )).thenReturn(Set.of(updatedHashtag));

        when(imageReplaceService.replace(
                USER_ID,
                review,
                request.imageIds(),
                request.thumbnailImageId()
        )).thenReturn(null);

        when(followRepository.findActiveFollowerIds(
                USER_ID
        )).thenReturn(List.of(2L, 3L));

        ReviewCreateResponse response =
                service.update(
                        USER_ID,
                        REVIEW_ID,
                        request
                );

        assertEquals(REVIEW_ID, response.id());
        assertEquals(
                ReviewStatus.PUBLISHED,
                response.status()
        );

        verify(review).publish(
                any(OffsetDateTime.class)
        );

        verify(publishEffectsService).apply(
                eq(user),
                eq(book),
                eq((short) 9),
                eq(Set.of(updatedHashtag)),
                any(OffsetDateTime.class)
        );
        verify(notificationEventService)
                .createNewReviewNotification(
                        2L,
                        USER_ID,
                        REVIEW_ID
                );

        verify(notificationEventService)
                .createNewReviewNotification(
                        3L,
                        USER_ID,
                        REVIEW_ID
                );
    }

    private ReviewWriteRequest publishedRequest(
            Long bookId
    ) {
        return new ReviewWriteRequest(
                "수정 제목",
                "수정 본문",
                bookId,
                null,
                (short) 9,
                List.of(2L),
                List.of("수정태그"),
                List.of(),
                null,
                ReviewStatus.PUBLISHED
        );
    }
}