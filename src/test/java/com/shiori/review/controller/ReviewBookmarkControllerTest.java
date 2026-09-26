package com.shiori.review.controller;

import com.shiori.review.dto.response.ReviewBookmarkResponse;
import com.shiori.review.service.ReviewBookmarkService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ReviewBookmarkController.class)
class ReviewBookmarkControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ReviewBookmarkService bookmarkService;

    @MockitoBean
    private JwtDecoder jwtDecoder;

    @Test
    void savesBookmark() throws Exception {
        when(bookmarkService.save(42L, 10L))
                .thenReturn(
                        new ReviewBookmarkResponse(
                                true,
                                35
                        )
                );

        mockMvc.perform(
                        post("/api/v1/reviews/10/bookmark")
                                .with(jwt().jwt(token ->
                                        token.subject("42")
                                ))
                                .with(csrf())
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success")
                        .value(true))
                .andExpect(jsonPath("$.data.isBookmarked")
                        .value(true))
                .andExpect(jsonPath("$.data.bookmarkCount")
                        .value(35))
                .andExpect(jsonPath("$.error")
                        .doesNotExist());

        verify(bookmarkService).save(42L, 10L);
    }

    @Test
    void removesBookmark() throws Exception {
        when(bookmarkService.remove(42L, 10L))
                .thenReturn(
                        new ReviewBookmarkResponse(
                                false,
                                34
                        )
                );

        mockMvc.perform(
                        delete("/api/v1/reviews/10/bookmark")
                                .with(jwt().jwt(token ->
                                        token.subject("42")
                                ))
                                .with(csrf())
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success")
                        .value(true))
                .andExpect(jsonPath("$.data.isBookmarked")
                        .value(false))
                .andExpect(jsonPath("$.data.bookmarkCount")
                        .value(34))
                .andExpect(jsonPath("$.error")
                        .doesNotExist());

        verify(bookmarkService).remove(42L, 10L);
    }

    @Test
    void requiresLogin() throws Exception {
        mockMvc.perform(
                        post("/api/v1/reviews/10/bookmark")
                                .with(csrf())
                )
                .andExpect(status().isUnauthorized());
    }
}