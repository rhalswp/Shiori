package com.shiori.review.service;

import com.shiori.book.entity.Book;
import com.shiori.book.service.BookSelectionService;
import com.shiori.search.event.ReviewSearchIndexChangedEvent;
import com.shiori.search.service.SearchIndexTaskEnqueueService;
import com.shiori.emotion.entity.Emotion;
import com.shiori.global.exception.BusinessException;
import com.shiori.global.exception.ErrorCode;
import com.shiori.review.dto.request.ReviewWriteRequest;
import com.shiori.review.dto.response.ReviewCreateResponse;
import com.shiori.review.entity.Review;
import com.shiori.review.entity.ReviewStatus;
import com.shiori.review.repository.ReviewRepository;
import com.shiori.user.entity.User;
import com.shiori.user.repository.UserRepository;
import com.shiori.review.entity.Hashtag;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anySet;
import static org.mockito.ArgumentMatchers.anyShort;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ReviewPublishServiceTest {

    private UserRepository userRepository;
    private ReviewRepository reviewRepository;
    private BookSelectionService bookService;
    private EmotionService emotionService;
    private HashtagService hashtagService;
    private ImageAttachService imageService;
    private ReviewPublishEffectsService effectsService;
    private ReviewPublishService publishService;
    private ApplicationEventPublisher eventPublisher;
    private SearchIndexTaskEnqueueService searchIndexTaskEnqueueService;

    @BeforeEach
    void setUp() {
        userRepository =
                mock(UserRepository.class);
        reviewRepository =
                mock(ReviewRepository.class);
        bookService =
                mock(BookSelectionService.class);
        emotionService =
                mock(EmotionService.class);
        hashtagService =
                mock(HashtagService.class);
        imageService =
                mock(ImageAttachService.class);
        effectsService =
                mock(ReviewPublishEffectsService.class);

        eventPublisher = mock(ApplicationEventPublisher.class);

        searchIndexTaskEnqueueService =
                mock(SearchIndexTaskEnqueueService.class);

        publishService = new ReviewPublishService(
                userRepository,
                reviewRepository,
                bookService,
                emotionService,
                hashtagService,
                imageService,
                effectsService,
                eventPublisher,
                searchIndexTaskEnqueueService
        );
    }

    @Test
    void publishesReview() {
        User user = mock(User.class);
        Book book = mock(Book.class);
        Emotion emotion = mock(Emotion.class);
        Hashtag hashtag = mock(Hashtag.class);

        when(userRepository.findByIdForUpdate(1L))
                .thenReturn(Optional.of(user));

        when(bookService.resolveForUpdate(2L))
                .thenReturn(book);

        when(book.getId())
                .thenReturn(2L);

        when(hashtag.getId())
                .thenReturn(30L);

        when(book.getThumbnailUrl())
                .thenReturn(
                        "https://image.example/book.jpg"
                );

        when(reviewRepository
                .existsByUser_IdAndBook_IdAndStatusAndDeletedAtIsNull(
                        1L,
                        2L,
                        ReviewStatus.PUBLISHED
                ))
                .thenReturn(false);

        when(emotionService.resolve(List.of(3L)))
                .thenReturn(Set.of(emotion));

        when(hashtagService.resolve(List.of("소설")))
                .thenReturn(Set.of(hashtag));

        when(reviewRepository.save(any(Review.class)))
                .thenAnswer(invocation -> {
                    Review review =
                            invocation.getArgument(0);

                    ReflectionTestUtils.setField(
                            review,
                            "id",
                            10L
                    );

                    return review;
                });

        ReviewCreateResponse response =
                publishService.publish(
                        1L,
                        request(
                                ReviewStatus.PUBLISHED
                        )
                );

        assertEquals(
                10L,
                response.id()
        );

        assertEquals(
                ReviewStatus.PUBLISHED,
                response.status()
        );

        ArgumentCaptor<Review> captor =
                ArgumentCaptor.forClass(
                        Review.class
                );

        verify(reviewRepository).save(
                captor.capture()
        );

        Review review = captor.getValue();

        assertEquals(
                "제목",
                review.getTitle()
        );
        assertEquals(
                "본문",
                review.getContent()
        );
        assertEquals(
                (short) 8,
                review.getRating()
        );
        assertEquals(
                book,
                review.getBook()
        );
        assertEquals(
                ReviewStatus.PUBLISHED,
                review.getStatus()
        );
        assertNotNull(
                review.getPublishedAt()
        );
        assertEquals(
                "https://image.example/book.jpg",
                review.getThumbnailUrl()
        );

        verify(imageService).attach(
                1L,
                review,
                List.of(),
                null
        );

        verify(effectsService).apply(
                user,
                book,
                (short) 8,
                review.getHashtags(),
                review.getPublishedAt()
        );

        verify(searchIndexTaskEnqueueService)
                .enqueueReviewChange(10L, 2L, 1L);

        verify(searchIndexTaskEnqueueService)
                .enqueueHashtagChanges(Set.of(30L));

        ArgumentCaptor<ReviewSearchIndexChangedEvent> eventCaptor =
                ArgumentCaptor.forClass(ReviewSearchIndexChangedEvent.class);

        verify(eventPublisher).publishEvent(eventCaptor.capture());

        assertEquals(10L, eventCaptor.getValue().reviewId());
        assertEquals(2L, eventCaptor.getValue().bookId());
        assertEquals(1L, eventCaptor.getValue().authorUserId());
        assertEquals(
                Set.of(30L),
                eventCaptor.getValue().hashtagIds()
        );
    }

    @Test
    void rejectsDuplicateReview() {
        User user = mock(User.class);
        Book book = mock(Book.class);

        when(userRepository.findByIdForUpdate(1L))
                .thenReturn(Optional.of(user));

        when(bookService.resolveForUpdate(2L))
                .thenReturn(book);

        when(book.getId())
                .thenReturn(2L);

        when(reviewRepository
                .existsByUser_IdAndBook_IdAndStatusAndDeletedAtIsNull(
                        1L,
                        2L,
                        ReviewStatus.PUBLISHED
                ))
                .thenReturn(true);

        BusinessException exception =
                assertThrows(
                        BusinessException.class,
                        () -> publishService.publish(
                                1L,
                                request(
                                        ReviewStatus.PUBLISHED
                                )
                        )
                );

        assertEquals(
                ErrorCode.DUPLICATE_REVIEW,
                exception.getErrorCode()
        );

        verify(reviewRepository, never())
                .save(any(Review.class));

        verify(effectsService, never())
                .apply(
                        any(),
                        any(),
                        anyShort(),
                        anySet(),
                        any()
                );
    }

    @Test
    void rejectsDraftStatus() {
        BusinessException exception =
                assertThrows(
                        BusinessException.class,
                        () -> publishService.publish(
                                1L,
                                request(
                                        ReviewStatus.DRAFT
                                )
                        )
                );

        assertEquals(
                ErrorCode.INVALID_INPUT,
                exception.getErrorCode()
        );

        verify(userRepository, never())
                .findByIdForUpdate(any());
    }

    private ReviewWriteRequest request(
            ReviewStatus status
    ) {
        return new ReviewWriteRequest(
                "제목",
                "본문",
                2L,
                null,
                (short) 8,
                List.of(3L),
                List.of("소설"),
                List.of(),
                null,
                status
        );
    }
}