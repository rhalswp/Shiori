package com.shiori.main.controller;

import com.shiori.global.security.config.SecurityConfig;
import com.shiori.global.security.handler.RestAccessDeniedHandler;
import com.shiori.global.security.handler.RestAuthenticationEntryPoint;
import com.shiori.global.security.jwt.JwtRoleConverter;
import com.shiori.main.dto.response.PopularReviewResponse;
import com.shiori.main.dto.response.PopularReviewsResponse;
import com.shiori.main.service.MainPopularReviewService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.OffsetDateTime;
import java.util.List;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(MainPopularReviewController.class)
@Import(SecurityConfig.class)
class MainPopularReviewControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private MainPopularReviewService popularReviewService;

    @MockitoBean
    private JwtDecoder jwtDecoder;

    @MockitoBean
    private JwtRoleConverter jwtRoleConverter;

    @MockitoBean
    private RestAuthenticationEntryPoint authenticationEntryPoint;

    @MockitoBean
    private RestAccessDeniedHandler accessDeniedHandler;

    @Test
    void returnsPopularReviewsWithoutAuthentication() throws Exception {
        PopularReviewResponse review = new PopularReviewResponse(
                501L,
                "인생을 바꾼 책",
                "https://example.com/cover.jpg",
                (short) 9,
                new PopularReviewResponse.BookSummary(
                        101L, "데미안", "헤르만 헤세"
                ),
                new PopularReviewResponse.AuthorSummary(
                        42L, "Shiori_001", null
                ),
                34,
                5,
                12,
                OffsetDateTime.parse("2026-09-26T10:00:00+09:00")
        );
        when(popularReviewService.getPopularReviewsResponse())
                .thenReturn(new PopularReviewsResponse(List.of(review)));

        mockMvc.perform(get("/api/v1/main/popular-reviews"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.reviews[0].id").value(501))
                .andExpect(jsonPath("$.data.reviews[0].book.title").value("데미안"))
                .andExpect(jsonPath("$.data.reviews[0].author.nickname")
                        .value("Shiori_001"))
                .andExpect(jsonPath("$.error").isEmpty());
    }

    @Test
    void returnsEmptyListWhenNoReviewsQualify() throws Exception {
        when(popularReviewService.getPopularReviewsResponse())
                .thenReturn(new PopularReviewsResponse(List.of()));

        mockMvc.perform(get("/api/v1/main/popular-reviews"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.reviews").isEmpty());
    }
}