package com.shiori.review.controller;

import com.shiori.global.security.config.SecurityConfig;
import com.shiori.global.security.handler.RestAccessDeniedHandler;
import com.shiori.global.security.handler.RestAuthenticationEntryPoint;
import com.shiori.global.security.jwt.JwtRoleConverter;
import com.shiori.review.dto.request.CommentCreateRequest;
import com.shiori.review.dto.response.CommentCreateResponse;
import com.shiori.review.dto.response.CommentListResponse;
import com.shiori.review.dto.response.CommentResponse;
import com.shiori.review.service.CommentCreateService;
import com.shiori.review.service.CommentQueryService;
import jakarta.servlet.http.HttpServletResponse;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ReviewCommentController.class)
@Import(SecurityConfig.class)
class ReviewCommentControllerTest {

    private static final Long REVIEW_ID = 10L;

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private CommentCreateService commentCreateService;

    @MockitoBean
    private CommentQueryService commentQueryService;

    @MockitoBean
    private JwtDecoder jwtDecoder;

    @MockitoBean
    private JwtRoleConverter jwtRoleConverter;

    @MockitoBean
    private RestAuthenticationEntryPoint authenticationEntryPoint;

    @MockitoBean
    private RestAccessDeniedHandler accessDeniedHandler;

    @Test
    void returnsCommentsForGuest() throws Exception {
        when(commentQueryService.getComments(
                REVIEW_ID,
                null
        )).thenReturn(commentList(false));

        mockMvc.perform(
                        get(
                                "/api/v1/reviews/{reviewId}/comments",
                                REVIEW_ID
                        )
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success")
                        .value(true))
                .andExpect(jsonPath("$.data.content.length()")
                        .value(1))
                .andExpect(jsonPath("$.data.content[0].id")
                        .value(100))
                .andExpect(jsonPath("$.data.content[0].content")
                        .value("부모 댓글"))
                .andExpect(jsonPath("$.data.content[0].isMine")
                        .value(false))
                .andExpect(jsonPath(
                        "$.data.content[0].isDeleted"
                ).value(false))
                .andExpect(jsonPath(
                        "$.data.content[0].replies.length()"
                ).value(1))
                .andExpect(jsonPath(
                        "$.data.content[0].replies[0].id"
                ).value(101))
                .andExpect(jsonPath(
                        "$.data.content[0].replies[0].replyToUser.id"
                ).value(20));

        verify(commentQueryService).getComments(
                REVIEW_ID,
                null
        );
    }

    @Test
    void returnsViewerOwnership() throws Exception {
        when(commentQueryService.getComments(
                REVIEW_ID,
                20L
        )).thenReturn(commentList(true));

        mockMvc.perform(
                        get(
                                "/api/v1/reviews/{reviewId}/comments",
                                REVIEW_ID
                        )
                                .with(jwt().jwt(token ->
                                        token.subject("20")
                                ))
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content[0].isMine")
                        .value(true));

        verify(commentQueryService).getComments(
                REVIEW_ID,
                20L
        );
    }

    @Test
    void createsComment() throws Exception {
        when(commentCreateService.create(
                eq(42L),
                eq(REVIEW_ID),
                any(CommentCreateRequest.class)
        )).thenReturn(
                new CommentCreateResponse(
                        100L,
                        null,
                        5
                )
        );

        mockMvc.perform(
                        post(
                                "/api/v1/reviews/{reviewId}/comments",
                                REVIEW_ID
                        )
                                .with(jwt().jwt(token ->
                                        token.subject("42")
                                ))
                                .contentType(
                                        MediaType.APPLICATION_JSON
                                )
                                .content("""
                                        {
                                          "content": "좋은 리뷰네요.",
                                          "replyToCommentId": null
                                        }
                                        """)
                )
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success")
                        .value(true))
                .andExpect(jsonPath("$.data.id")
                        .value(100))
                .andExpect(jsonPath("$.data.parentId")
                        .isEmpty())
                .andExpect(jsonPath("$.data.commentCount")
                        .value(5))
                .andExpect(jsonPath("$.error")
                        .isEmpty());

        verify(commentCreateService).create(
                eq(42L),
                eq(REVIEW_ID),
                any(CommentCreateRequest.class)
        );
    }

    @Test
    void rejectsBlankContent() throws Exception {
        mockMvc.perform(
                        post(
                                "/api/v1/reviews/{reviewId}/comments",
                                REVIEW_ID
                        )
                                .with(jwt().jwt(token ->
                                        token.subject("42")
                                ))
                                .contentType(
                                        MediaType.APPLICATION_JSON
                                )
                                .content("""
                                        {
                                          "content": "   ",
                                          "replyToCommentId": null
                                        }
                                        """)
                )
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.code")
                        .value("INVALID_INPUT"))
                .andExpect(
                        jsonPath(
                                "$.error.fields.content"
                        ).value(
                                "댓글 내용을 입력해 주세요."
                        )
                );

        verifyNoInteractions(commentCreateService);
    }

    @Test
    void requiresLogin() throws Exception {
        doAnswer(invocation -> {
            HttpServletResponse response =
                    invocation.getArgument(1);

            response.setStatus(
                    HttpServletResponse.SC_UNAUTHORIZED
            );

            return null;
        }).when(authenticationEntryPoint)
                .commence(
                        any(),
                        any(),
                        any()
                );

        mockMvc.perform(
                        post(
                                "/api/v1/reviews/{reviewId}/comments",
                                REVIEW_ID
                        )
                                .contentType(
                                        MediaType.APPLICATION_JSON
                                )
                                .content("""
                                        {
                                          "content": "좋은 리뷰네요."
                                        }
                                        """)
                )
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(commentCreateService);
    }

    private CommentListResponse commentList(
            boolean mine
    ) {
        CommentResponse.UserInfo author =
                new CommentResponse.UserInfo(
                        20L,
                        "작성자",
                        "author.jpg"
                );

        CommentResponse.UserInfo replier =
                new CommentResponse.UserInfo(
                        30L,
                        "답글 작성자",
                        "replier.jpg"
                );

        CommentResponse reply =
                new CommentResponse(
                        101L,
                        "답글",
                        replier,
                        author,
                        time(13),
                        false,
                        false,
                        List.of()
                );

        CommentResponse parent =
                new CommentResponse(
                        100L,
                        "부모 댓글",
                        author,
                        null,
                        time(12),
                        mine,
                        false,
                        List.of(reply)
                );

        return new CommentListResponse(
                List.of(parent)
        );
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