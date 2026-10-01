package com.shiori.review.entity;

import com.shiori.user.entity.User;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.Mockito.mock;

class CommentDeleteTest {

    @Test
    void deletesComment() {
        Review review = mock(Review.class);
        User user = mock(User.class);

        Comment comment = Comment.create(
                review,
                user,
                "댓글 내용"
        );

        comment.delete();

        assertNotNull(comment.getDeletedAt());
    }

    @Test
    void deletesOnce() {
        Review review = mock(Review.class);
        User user = mock(User.class);

        Comment comment = Comment.create(
                review,
                user,
                "댓글 내용"
        );

        comment.delete();
        var deletedAt = comment.getDeletedAt();

        comment.delete();

        assertEquals(
                deletedAt,
                comment.getDeletedAt()
        );
    }
}