package com.shiori.review.service;

import com.shiori.global.exception.BusinessException;
import com.shiori.global.exception.ErrorCode;
import com.shiori.notification.service.NotificationEventService;
import com.shiori.review.dto.request.CommentCreateRequest;
import com.shiori.review.dto.response.CommentCreateResponse;
import com.shiori.review.entity.Comment;
import com.shiori.review.entity.Review;
import com.shiori.review.entity.ReviewStatus;
import com.shiori.review.repository.CommentRepository;
import com.shiori.review.repository.ReviewRepository;
import com.shiori.user.entity.User;
import com.shiori.user.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CommentCreateServiceTest {

    private static final Long USER_ID = 1L;
    private static final Long REVIEW_ID = 10L;
    private static final Long COMMENT_ID = 100L;

    @Mock
    private UserRepository userRepository;

    @Mock
    private ReviewRepository reviewRepository;

    @Mock
    private CommentRepository commentRepository;

    @Mock
    private NotificationEventService notificationEventService;

    @Mock
    private User actor;

    @Mock
    private User reviewOwner;

    @Mock
    private User replyRecipient;

    @Mock
    private Review review;

    @Mock
    private Review otherReview;

    @Mock
    private Comment target;

    @Mock
    private Comment root;

    @Mock
    private Comment saved;

    private CommentCreateService service;

    @BeforeEach
    void setUp() {
        service = new CommentCreateService(
                userRepository,
                reviewRepository,
                commentRepository,
                notificationEventService
        );
    }

    @Test
    void createsComment() {
        when(userRepository.findByIdAndDeletedAtIsNull(
                USER_ID
        )).thenReturn(Optional.of(actor));

        when(reviewRepository.findByIdForUpdate(
                REVIEW_ID
        )).thenReturn(Optional.of(review));

        when(review.getId()).thenReturn(REVIEW_ID);
        when(review.getStatus())
                .thenReturn(ReviewStatus.PUBLISHED);
        when(review.getUser())
                .thenReturn(reviewOwner);
        when(reviewOwner.getId()).thenReturn(2L);

        when(commentRepository.save(any(Comment.class)))
                .thenReturn(saved);
        when(saved.getId()).thenReturn(COMMENT_ID);

        when(reviewRepository.incrementCommentCount(
                REVIEW_ID,
                ReviewStatus.PUBLISHED
        )).thenReturn(1);

        when(reviewRepository.findCommentCount(
                REVIEW_ID,
                ReviewStatus.PUBLISHED
        )).thenReturn(Optional.of(5));

        CommentCreateResponse response = service.create(
                USER_ID,
                REVIEW_ID,
                new CommentCreateRequest(
                        "좋은 리뷰네요.",
                        null
                )
        );

        ArgumentCaptor<Comment> captor =
                ArgumentCaptor.forClass(Comment.class);

        verify(commentRepository).save(captor.capture());

        Comment created = captor.getValue();

        assertAll(
                () -> assertEquals(
                        COMMENT_ID,
                        response.id()
                ),
                () -> assertNull(response.parentId()),
                () -> assertEquals(
                        5,
                        response.commentCount()
                ),
                () -> assertSame(
                        review,
                        created.getReview()
                ),
                () -> assertSame(
                        actor,
                        created.getUser()
                ),
                () -> assertEquals(
                        "좋은 리뷰네요.",
                        created.getContent()
                ),
                () -> assertNull(created.getParent()),
                () -> assertNull(
                        created.getReplyToUser()
                )
        );

        verify(notificationEventService)
                .createCommentNotification(
                        2L,
                        USER_ID,
                        REVIEW_ID
                );
    }

    @Test
    void createsNestedReply() {
        when(userRepository.findByIdAndDeletedAtIsNull(
                USER_ID
        )).thenReturn(Optional.of(actor));

        when(reviewRepository.findByIdForUpdate(
                REVIEW_ID
        )).thenReturn(Optional.of(review));

        when(review.getId()).thenReturn(REVIEW_ID);
        when(review.getStatus())
                .thenReturn(ReviewStatus.PUBLISHED);

        when(commentRepository.findByIdForUpdate(12L))
                .thenReturn(Optional.of(target));

        when(target.getReview()).thenReturn(review);
        when(target.getParent()).thenReturn(root);
        when(target.getUser()).thenReturn(replyRecipient);

        when(root.getId()).thenReturn(11L);
        when(replyRecipient.getId()).thenReturn(3L);

        when(commentRepository.save(any(Comment.class)))
                .thenReturn(saved);
        when(saved.getId()).thenReturn(COMMENT_ID);
        when(saved.getParent()).thenReturn(root);

        when(reviewRepository.incrementCommentCount(
                REVIEW_ID,
                ReviewStatus.PUBLISHED
        )).thenReturn(1);

        when(reviewRepository.findCommentCount(
                REVIEW_ID,
                ReviewStatus.PUBLISHED
        )).thenReturn(Optional.of(6));

        CommentCreateResponse response = service.create(
                USER_ID,
                REVIEW_ID,
                new CommentCreateRequest(
                        "저도 동의합니다.",
                        12L
                )
        );

        ArgumentCaptor<Comment> captor =
                ArgumentCaptor.forClass(Comment.class);

        verify(commentRepository).save(captor.capture());

        Comment created = captor.getValue();

        assertAll(
                () -> assertEquals(
                        COMMENT_ID,
                        response.id()
                ),
                () -> assertEquals(
                        11L,
                        response.parentId()
                ),
                () -> assertEquals(
                        6,
                        response.commentCount()
                ),
                () -> assertSame(
                        root,
                        created.getParent()
                ),
                () -> assertSame(
                        replyRecipient,
                        created.getReplyToUser()
                )
        );

        verify(notificationEventService)
                .createReplyNotification(
                        3L,
                        USER_ID,
                        COMMENT_ID
                );
    }

    @Test
    void rejectsForeignReply() {
        when(userRepository.findByIdAndDeletedAtIsNull(
                USER_ID
        )).thenReturn(Optional.of(actor));

        when(reviewRepository.findByIdForUpdate(
                REVIEW_ID
        )).thenReturn(Optional.of(review));

        when(review.getStatus())
                .thenReturn(ReviewStatus.PUBLISHED);

        when(commentRepository.findByIdForUpdate(12L))
                .thenReturn(Optional.of(target));

        when(target.getReview()).thenReturn(otherReview);
        when(otherReview.getId()).thenReturn(99L);

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> service.create(
                        USER_ID,
                        REVIEW_ID,
                        new CommentCreateRequest(
                                "잘못된 답글",
                                12L
                        )
                )
        );

        assertEquals(
                ErrorCode.COMMENT_NOT_FOUND,
                exception.getErrorCode()
        );

        verify(commentRepository, never())
                .save(any(Comment.class));

        verify(reviewRepository, never())
                .incrementCommentCount(
                        REVIEW_ID,
                        ReviewStatus.PUBLISHED
                );
    }
}