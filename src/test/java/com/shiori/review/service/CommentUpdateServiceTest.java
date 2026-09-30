package com.shiori.review.service;

import com.shiori.global.exception.BusinessException;
import com.shiori.review.dto.request.CommentUpdateRequest;
import com.shiori.review.dto.response.CommentUpdateResponse;
import com.shiori.review.entity.Comment;
import com.shiori.review.repository.CommentRepository;
import com.shiori.user.entity.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;
import java.time.OffsetDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CommentUpdateServiceTest {

    private static final Long USER_ID = 1L;
    private static final Long OTHER_USER_ID = 2L;
    private static final Long COMMENT_ID = 10L;

    @Mock
    private CommentRepository commentRepository;

    @Mock
    private Comment comment;

    @Mock
    private User author;

    private CommentUpdateService commentUpdateService;

    @BeforeEach
    void setUp() {
        commentUpdateService = new CommentUpdateService(
                commentRepository
        );
    }

    @Test
    void updatesOwnComment() {
        CommentUpdateRequest request =
                new CommentUpdateRequest("수정한 댓글");

        when(commentRepository.findAnyByIdForUpdate(COMMENT_ID))
                .thenReturn(Optional.of(comment));
        when(comment.getUser()).thenReturn(author);
        when(author.getId()).thenReturn(USER_ID);
        when(comment.getId()).thenReturn(COMMENT_ID);
        when(comment.getContent()).thenReturn("수정한 댓글");

        CommentUpdateResponse response =
                commentUpdateService.update(
                        USER_ID,
                        COMMENT_ID,
                        request
                );

        verify(comment).updateContent("수정한 댓글");
        assertEquals(COMMENT_ID, response.id());
        assertEquals("수정한 댓글", response.content());
    }

    @Test
    void rejectsOtherUser() {
        CommentUpdateRequest request =
                new CommentUpdateRequest("수정 시도");

        when(commentRepository.findAnyByIdForUpdate(COMMENT_ID))
                .thenReturn(Optional.of(comment));
        when(comment.getUser()).thenReturn(author);
        when(author.getId()).thenReturn(OTHER_USER_ID);

        assertThrows(
                BusinessException.class,
                () -> commentUpdateService.update(
                        USER_ID,
                        COMMENT_ID,
                        request
                )
        );

        verify(comment, never()).updateContent(request.content());
    }

    @Test
    void rejectsMissingComment() {
        CommentUpdateRequest request =
                new CommentUpdateRequest("수정 시도");

        when(commentRepository.findAnyByIdForUpdate(COMMENT_ID))
                .thenReturn(Optional.empty());

        assertThrows(
                BusinessException.class,
                () -> commentUpdateService.update(
                        USER_ID,
                        COMMENT_ID,
                        request
                )
        );
    }

    @Test
    void rejectsDeletedComment() {
        CommentUpdateRequest request =
                new CommentUpdateRequest("수정 시도");

        when(commentRepository.findAnyByIdForUpdate(COMMENT_ID))
                .thenReturn(Optional.of(comment));
        when(comment.getDeletedAt())
                .thenReturn(OffsetDateTime.now());

        assertThrows(
                BusinessException.class,
                () -> commentUpdateService.update(
                        USER_ID,
                        COMMENT_ID,
                        request
                )
        );

        verify(comment, never()).updateContent(request.content());
    }
}