package com.shiori.review.controller;

import com.shiori.global.security.config.SecurityConfig;
import com.shiori.global.security.handler.RestAccessDeniedHandler;
import com.shiori.global.security.handler.RestAuthenticationEntryPoint;
import com.shiori.global.security.jwt.JwtRoleConverter;
import com.shiori.review.dto.request.CommentCreateRequest;
import com.shiori.review.dto.response.CommentCreateResponse;
import com.shiori.review.service.CommentCreateService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import jakarta.servlet.http.HttpServletResponse;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.mockito.Mockito.doAnswer;

@WebMvcTest(ReviewCommentController.class)
@Import(SecurityConfig.class)
class ReviewCommentControllerTest {

    private static final Long REVIEW_ID = 10L;

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private CommentCreateService commentCreateService;

    @MockitoBean
    private JwtDecoder jwtDecoder;

    @MockitoBean
    private JwtRoleConverter jwtRoleConverter;

    @MockitoBean
    private RestAuthenticationEntryPoint authenticationEntryPoint;

    @MockitoBean
    private RestAccessDeniedHandler accessDeniedHandler;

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
}