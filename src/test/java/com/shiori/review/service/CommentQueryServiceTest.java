package com.shiori.review.service;

import com.shiori.global.exception.BusinessException;
import com.shiori.global.exception.ErrorCode;
import com.shiori.review.dto.response.CommentListResponse;
import com.shiori.review.entity.Comment;
import com.shiori.review.entity.Review;
import com.shiori.review.entity.ReviewStatus;
import com.shiori.review.repository.CommentRepository;
import com.shiori.review.repository.ReviewRepository;
import com.shiori.user.entity.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CommentQueryServiceTest {

    private static final Long REVIEW_ID = 10L;
    private static final Long VIEWER_ID = 20L;

    @Mock
    private ReviewRepository reviewRepository;

    @Mock
    private CommentRepository commentRepository;

    private CommentQueryService service;

    @BeforeEach
    void setUp() {
        service = new CommentQueryService(
                reviewRepository,
                commentRepository
        );
    }

    @Test
    void returnsNestedComments() {
        Review review = publishedReview();

        User author = user(
                VIEWER_ID,
                "작성자",
                "author.jpg"
        );

        User replier = user(
                30L,
                "답글 작성자",
                "replier.jpg"
        );

        OffsetDateTime parentCreatedAt = time(12);
        OffsetDateTime replyCreatedAt = time(13);

        Comment parent = mock(Comment.class);
        when(parent.getId()).thenReturn(100L);
        when(parent.getParent()).thenReturn(null);
        when(parent.getContent()).thenReturn("부모 댓글");
        when(parent.getUser()).thenReturn(author);
        when(parent.getCreatedAt())
                .thenReturn(parentCreatedAt);
        when(parent.getDeletedAt()).thenReturn(null);

        Comment reply = mock(Comment.class);
        when(reply.getId()).thenReturn(101L);
        when(reply.getParent()).thenReturn(parent);
        when(reply.getContent()).thenReturn("답글");
        when(reply.getUser()).thenReturn(replier);
        when(reply.getReplyToUser()).thenReturn(author);
        when(reply.getCreatedAt())
                .thenReturn(replyCreatedAt);
        when(reply.getDeletedAt()).thenReturn(null);

        when(reviewRepository.findById(REVIEW_ID))
                .thenReturn(Optional.of(review));

        when(commentRepository.findAllByReviewId(REVIEW_ID))
                .thenReturn(List.of(parent, reply));

        CommentListResponse result =
                service.getComments(
                        REVIEW_ID,
                        VIEWER_ID
                );

        assertEquals(1, result.content().size());

        var parentResponse = result.content().getFirst();

        assertEquals(100L, parentResponse.id());
        assertEquals("부모 댓글", parentResponse.content());
        assertTrue(parentResponse.isMine());
        assertFalse(parentResponse.isDeleted());
        assertNull(parentResponse.replyToUser());
        assertEquals(1, parentResponse.replies().size());

        var replyResponse =
                parentResponse.replies().getFirst();

        assertEquals(101L, replyResponse.id());
        assertEquals("답글", replyResponse.content());
        assertFalse(replyResponse.isMine());
        assertEquals(
                VIEWER_ID,
                replyResponse.replyToUser().id()
        );
        assertTrue(replyResponse.replies().isEmpty());
    }

    @Test
    void keepsDeletedParent() {
        Review review = publishedReview();

        User author = user(
                VIEWER_ID,
                "작성자",
                "author.jpg"
        );

        User replier = user(
                30L,
                "답글 작성자",
                "replier.jpg"
        );

        OffsetDateTime deletedAt = time(14);

        Comment parent = mock(Comment.class);
        when(parent.getId()).thenReturn(200L);
        when(parent.getParent()).thenReturn(null);
        when(parent.getUser()).thenReturn(author);
        when(parent.getCreatedAt()).thenReturn(time(12));
        when(parent.getDeletedAt()).thenReturn(deletedAt);

        Comment reply = mock(Comment.class);
        when(reply.getId()).thenReturn(201L);
        when(reply.getParent()).thenReturn(parent);
        when(reply.getContent()).thenReturn("남아 있는 답글");
        when(reply.getUser()).thenReturn(replier);
        when(reply.getReplyToUser()).thenReturn(author);
        when(reply.getCreatedAt()).thenReturn(time(13));
        when(reply.getDeletedAt()).thenReturn(null);

        when(reviewRepository.findById(REVIEW_ID))
                .thenReturn(Optional.of(review));

        when(commentRepository.findAllByReviewId(REVIEW_ID))
                .thenReturn(List.of(parent, reply));

        CommentListResponse result =
                service.getComments(
                        REVIEW_ID,
                        VIEWER_ID
                );

        assertEquals(1, result.content().size());
        assertEquals(
                "삭제된 댓글입니다",
                result.content().getFirst().content()
        );
        assertTrue(result.content().getFirst().isDeleted());
        assertEquals(
                1,
                result.content().getFirst().replies().size()
        );
    }

    @Test
    void keepsDeletedCommentWithoutReplies() {
        Review review = publishedReview();

        User author = user(
                VIEWER_ID,
                "작성자",
                "author.jpg"
        );

        Comment deleted = mock(Comment.class);
        when(deleted.getId()).thenReturn(250L);
        when(deleted.getParent()).thenReturn(null);
        when(deleted.getUser()).thenReturn(author);
        when(deleted.getCreatedAt()).thenReturn(time(12));
        when(deleted.getDeletedAt()).thenReturn(time(14));

        when(reviewRepository.findById(REVIEW_ID))
                .thenReturn(Optional.of(review));

        when(commentRepository.findAllByReviewId(REVIEW_ID))
                .thenReturn(List.of(deleted));

        CommentListResponse result =
                service.getComments(
                        REVIEW_ID,
                        VIEWER_ID
                );

        assertEquals(1, result.content().size());
        assertEquals(
                "삭제된 댓글입니다",
                result.content().getFirst().content()
        );
        assertTrue(result.content().getFirst().isDeleted());
        assertFalse(result.content().getFirst().isMine());
        assertTrue(
                result.content()
                        .getFirst()
                        .replies()
                        .isEmpty()
        );
    }

    @Test
    void keepsDeletedReply() {
        Review review = publishedReview();

        User author = user(
                VIEWER_ID,
                "작성자",
                "author.jpg"
        );

        User replier = user(
                30L,
                "답글 작성자",
                "replier.jpg"
        );

        Comment parent = mock(Comment.class);
        when(parent.getId()).thenReturn(300L);
        when(parent.getParent()).thenReturn(null);
        when(parent.getContent()).thenReturn("부모 댓글");
        when(parent.getUser()).thenReturn(author);
        when(parent.getCreatedAt()).thenReturn(time(12));
        when(parent.getDeletedAt()).thenReturn(null);

        Comment deletedReply = mock(Comment.class);
        when(deletedReply.getId()).thenReturn(301L);
        when(deletedReply.getParent()).thenReturn(parent);
        when(deletedReply.getUser()).thenReturn(replier);
        when(deletedReply.getReplyToUser()).thenReturn(author);
        when(deletedReply.getCreatedAt()).thenReturn(time(13));
        when(deletedReply.getDeletedAt())
                .thenReturn(time(14));

        when(reviewRepository.findById(REVIEW_ID))
                .thenReturn(Optional.of(review));

        when(commentRepository.findAllByReviewId(REVIEW_ID))
                .thenReturn(List.of(parent, deletedReply));

        CommentListResponse result =
                service.getComments(
                        REVIEW_ID,
                        VIEWER_ID
                );

        assertEquals(1, result.content().size());

        var replies = result.content()
                .getFirst()
                .replies();

        assertEquals(1, replies.size());
        assertEquals(
                "삭제된 댓글입니다",
                replies.getFirst().content()
        );
        assertTrue(replies.getFirst().isDeleted());
        assertFalse(replies.getFirst().isMine());
    }

    @Test
    void rejectsMissingReview() {
        when(reviewRepository.findById(REVIEW_ID))
                .thenReturn(Optional.empty());

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> service.getComments(
                        REVIEW_ID,
                        null
                )
        );

        assertEquals(
                ErrorCode.REVIEW_NOT_FOUND,
                exception.getErrorCode()
        );
    }

    private Review publishedReview() {
        Review review = mock(Review.class);

        when(review.getDeletedAt()).thenReturn(null);
        when(review.getStatus())
                .thenReturn(ReviewStatus.PUBLISHED);

        return review;
    }

    private User user(
            Long id,
            String nickname,
            String profileImageUrl
    ) {
        User user = mock(User.class);

        when(user.getId()).thenReturn(id);
        when(user.getNickname()).thenReturn(nickname);
        when(user.getProfileImageUrl())
                .thenReturn(profileImageUrl);
        when(user.getDeletedAt()).thenReturn(null);

        return user;
    }

    private OffsetDateTime time(int hour) {
        return OffsetDateTime.of(
                2026,
                9,
                29,
                hour,
                0,
                0,
                0,
                ZoneOffset.UTC
        );
    }
}