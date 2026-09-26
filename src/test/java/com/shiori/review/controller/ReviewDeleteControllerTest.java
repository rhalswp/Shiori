package com.shiori.review.controller;

import com.shiori.review.service.ReviewDeleteService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.Mockito.verify;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ReviewDeleteController.class)
class ReviewDeleteControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ReviewDeleteService deleteService;

    @MockitoBean
    private JwtDecoder jwtDecoder;

    @Test
    void deletesOwnReview() throws Exception {
        mockMvc.perform(
                        delete("/api/v1/reviews/{reviewId}", 12L)
                                .with(
                                        jwt().jwt(token ->
                                                token.subject("42")
                                                        .claim(
                                                                "role",
                                                                "USER"
                                                        )
                                        )
                                )
                )
                .andExpect(status().isOk())
                .andExpect(
                        jsonPath("$.success")
                                .value(true)
                );

        verify(deleteService).delete(
                42L,
                12L
        );
    }

    @Test
    void requiresAuthentication() throws Exception {
        mockMvc.perform(
                        delete("/api/v1/reviews/{reviewId}", 12L)
                                .with(csrf())
                )
                .andExpect(
                        status().isUnauthorized()
                );
    }
}