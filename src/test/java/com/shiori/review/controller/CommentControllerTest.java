package com.shiori.review.controller;

import com.shiori.review.dto.request.CommentUpdateRequest;
import com.shiori.review.dto.response.CommentUpdateResponse;
import com.shiori.review.service.CommentUpdateService;
import com.shiori.review.service.CommentDeleteService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;


import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(CommentController.class)
class CommentControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private CommentUpdateService commentUpdateService;

    @MockitoBean
    private CommentDeleteService commentDeleteService;

    @MockitoBean
    private JwtDecoder jwtDecoder;

    @Test
    void updatesComment() throws Exception {
        when(commentUpdateService.update(
                eq(42L),
                eq(10L),
                any(CommentUpdateRequest.class)
        )).thenReturn(
                new CommentUpdateResponse(
                        10L,
                        "수정한 댓글"
                )
        );

        mockMvc.perform(
                        patch("/api/v1/comments/{commentId}", 10L)
                                .with(jwt().jwt(token ->
                                        token.subject("42")
                                ))
                                .with(csrf())
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("""
                                        {
                                          "content": "수정한 댓글"
                                        }
                                        """)
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.id").value(10))
                .andExpect(jsonPath("$.data.content")
                        .value("수정한 댓글"))
                .andExpect(jsonPath("$.error").doesNotExist());

        verify(commentUpdateService).update(
                eq(42L),
                eq(10L),
                any(CommentUpdateRequest.class)
        );
    }

    @Test
    void rejectsBlankContent() throws Exception {
        mockMvc.perform(
                        patch("/api/v1/comments/{commentId}", 10L)
                                .with(jwt().jwt(token ->
                                        token.subject("42")
                                ))
                                .with(csrf())
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("""
                                        {
                                          "content": " "
                                        }
                                        """)
                )
                .andExpect(status().isBadRequest());

        verify(commentUpdateService, never()).update(
                any(),
                any(),
                any()
        );
    }

    @Test
    void deletesComment() throws Exception {
        mockMvc.perform(
                        delete(
                                "/api/v1/comments/{commentId}",
                                10L
                        )
                                .with(jwt().jwt(token ->
                                        token.subject("42")
                                ))
                                .with(csrf())
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.error").doesNotExist());

        verify(commentDeleteService).delete(
                42L,
                10L
        );
    }

    @Test
    void requiresLoginForDelete() throws Exception {
        mockMvc.perform(
                        delete(
                                "/api/v1/comments/{commentId}",
                                10L
                        )
                                .with(csrf())
                )
                .andExpect(status().isUnauthorized());

        verify(commentDeleteService, never()).delete(
                any(),
                any()
        );
    }

    @Test
    void requiresLogin() throws Exception {
        mockMvc.perform(
                        patch("/api/v1/comments/{commentId}", 10L)
                                .with(csrf())
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("""
                                        {
                                          "content": "수정한 댓글"
                                        }
                                        """)
                )
                .andExpect(status().isUnauthorized());

        verify(commentUpdateService, never()).update(
                any(),
                any(),
                any()
        );
    }
}