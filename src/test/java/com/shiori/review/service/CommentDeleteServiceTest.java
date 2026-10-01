package com.shiori.review.service;

import com.shiori.global.exception.BusinessException;
import com.shiori.review.entity.Comment;
import com.shiori.review.entity.Review;
import com.shiori.review.entity.ReviewStatus;
import com.shiori.review.repository.CommentRepository;
import com.shiori.review.repository.ReviewRepository;
import com.shiori.user.entity.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.OffsetDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CommentDeleteServiceTest {

    private static final Long USER_ID = 1L;
    private static final Long OTHER_USER_ID = 2L;
    private static final Long COMMENT_ID = 10L;
    private static final Long REVIEW_ID = 20L;

    @Mock
    private CommentRepository commentRepository;

    @Mock
    private ReviewRepository reviewRepository;

    @Mock
    private Comment comment;

    @Mock
    private Review review;

    @Mock
    private User author;

    private CommentDeleteService commentDeleteService;

    @BeforeEach
    void setUp() {
        commentDeleteService = new CommentDeleteService(
                commentRepository,
                reviewRepository
        );
    }

    @Test
    void deletesComment() {
        givenLockedEntities();

        when(comment.getUser()).thenReturn(author);
        when(author.getId()).thenReturn(USER_ID);
        when(review.getStatus())
                .thenReturn(ReviewStatus.PUBLISHED);

        commentDeleteService.delete(
                USER_ID,
                COMMENT_ID
        );

        verify(comment).delete();
        verify(reviewRepository).decrementCommentCount(
                REVIEW_ID,
                ReviewStatus.PUBLISHED
        );

        InOrder locks = inOrder(
                reviewRepository,
                commentRepository
        );

        locks.verify(reviewRepository)
                .findByIdForUpdate(REVIEW_ID);
        locks.verify(commentRepository)
                .findAnyByIdForUpdate(COMMENT_ID);
    }

    @Test
    void rejectsMissingComment() {
        when(commentRepository.findReviewIdById(COMMENT_ID))
                .thenReturn(Optional.empty());

        assertThrows(
                BusinessException.class,
                () -> commentDeleteService.delete(
                        USER_ID,
                        COMMENT_ID
                )
        );

        verify(reviewRepository, never())
                .findByIdForUpdate(anyLong());
        verify(comment, never()).delete();
    }

    @Test
    void rejectsMissingReview() {
        when(commentRepository.findReviewIdById(COMMENT_ID))
                .thenReturn(Optional.of(REVIEW_ID));
        when(reviewRepository.findByIdForUpdate(REVIEW_ID))
                .thenReturn(Optional.empty());

        assertThrows(
                BusinessException.class,
                () -> commentDeleteService.delete(
                        USER_ID,
                        COMMENT_ID
                )
        );

        verify(commentRepository, never())
                .findAnyByIdForUpdate(COMMENT_ID);
        verify(comment, never()).delete();
    }

    @Test
    void rejectsDeletedComment() {
        givenLockedEntities();

        when(comment.getDeletedAt())
                .thenReturn(OffsetDateTime.now());

        assertThrows(
                BusinessException.class,
                () -> commentDeleteService.delete(
                        USER_ID,
                        COMMENT_ID
                )
        );

        verify(comment, never()).delete();
        verify(reviewRepository, never())
                .decrementCommentCount(
                        anyLong(),
                        any()
                );
    }

    @Test
    void rejectsOtherUser() {
        givenLockedEntities();

        when(comment.getUser()).thenReturn(author);
        when(author.getId()).thenReturn(OTHER_USER_ID);

        assertThrows(
                BusinessException.class,
                () -> commentDeleteService.delete(
                        USER_ID,
                        COMMENT_ID
                )
        );

        verify(comment, never()).delete();
        verify(reviewRepository, never())
                .decrementCommentCount(
                        anyLong(),
                        any()
                );
    }

    @Test
    void rejectsDeletedReview() {
        givenLockedEntities();

        when(comment.getUser()).thenReturn(author);
        when(author.getId()).thenReturn(USER_ID);
        when(review.getDeletedAt())
                .thenReturn(OffsetDateTime.now());

        assertThrows(
                BusinessException.class,
                () -> commentDeleteService.delete(
                        USER_ID,
                        COMMENT_ID
                )
        );

        verify(comment, never()).delete();
        verify(reviewRepository, never())
                .decrementCommentCount(
                        anyLong(),
                        any()
                );
    }

    private void givenLockedEntities() {
        when(commentRepository.findReviewIdById(COMMENT_ID))
                .thenReturn(Optional.of(REVIEW_ID));
        when(reviewRepository.findByIdForUpdate(REVIEW_ID))
                .thenReturn(Optional.of(review));
        when(commentRepository.findAnyByIdForUpdate(COMMENT_ID))
                .thenReturn(Optional.of(comment));
    }
}