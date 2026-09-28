package com.shiori.review.controller;

import com.shiori.review.dto.response.ReviewLikeResponse;
import com.shiori.review.service.ReviewLikeService;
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

@WebMvcTest(ReviewLikeController.class)
class ReviewLikeControllerTest {

    private static final Long USER_ID = 42L;
    private static final Long REVIEW_ID = 10L;

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ReviewLikeService likeService;

    @MockitoBean
    private JwtDecoder jwtDecoder;

    @Test
    void savesReviewLike() throws Exception {
        when(likeService.save(USER_ID, REVIEW_ID))
                .thenReturn(
                        new ReviewLikeResponse(
                                true,
                                3
                        )
                );

        mockMvc.perform(
                        post(
                                "/api/v1/reviews/{reviewId}/like",
                                REVIEW_ID
                        )
                                .with(jwt().jwt(token ->
                                        token.subject(
                                                USER_ID.toString()
                                        )
                                ))
                                .with(csrf())
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success")
                        .value(true))
                .andExpect(jsonPath("$.data.isLiked")
                        .value(true))
                .andExpect(jsonPath("$.data.likeCount")
                        .value(3))
                .andExpect(jsonPath("$.error")
                        .doesNotExist());

        verify(likeService).save(
                USER_ID,
                REVIEW_ID
        );
    }

    @Test
    void removesReviewLike() throws Exception {
        when(likeService.remove(USER_ID, REVIEW_ID))
                .thenReturn(
                        new ReviewLikeResponse(
                                false,
                                2
                        )
                );

        mockMvc.perform(
                        delete(
                                "/api/v1/reviews/{reviewId}/like",
                                REVIEW_ID
                        )
                                .with(jwt().jwt(token ->
                                        token.subject(
                                                USER_ID.toString()
                                        )
                                ))
                                .with(csrf())
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success")
                        .value(true))
                .andExpect(jsonPath("$.data.isLiked")
                        .value(false))
                .andExpect(jsonPath("$.data.likeCount")
                        .value(2))
                .andExpect(jsonPath("$.error")
                        .doesNotExist());

        verify(likeService).remove(
                USER_ID,
                REVIEW_ID
        );
    }

    @Test
    void rejectsUnauthenticatedLike() throws Exception {
        mockMvc.perform(
                        post(
                                "/api/v1/reviews/{reviewId}/like",
                                REVIEW_ID
                        )
                                .with(csrf())
                )
                .andExpect(status().isUnauthorized());
    }
}