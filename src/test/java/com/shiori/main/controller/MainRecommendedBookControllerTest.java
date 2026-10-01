package com.shiori.main.controller;

import com.shiori.global.security.config.SecurityConfig;
import com.shiori.global.security.handler.RestAccessDeniedHandler;
import com.shiori.global.security.handler.RestAuthenticationEntryPoint;
import com.shiori.global.security.jwt.JwtRoleConverter;
import com.shiori.main.dto.response.RecommendedBookResponse;
import com.shiori.main.dto.response.RecommendedBooksResponse;
import com.shiori.main.service.MainRecommendedBookService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import java.time.LocalDate;

import java.util.List;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(MainRecommendedBookController.class)
@Import(SecurityConfig.class)
class MainRecommendedBookControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private MainRecommendedBookService recommendedBookService;

    @MockitoBean
    private JwtDecoder jwtDecoder;

    @MockitoBean
    private JwtRoleConverter jwtRoleConverter;

    @MockitoBean
    private RestAuthenticationEntryPoint authenticationEntryPoint;

    @MockitoBean
    private RestAccessDeniedHandler accessDeniedHandler;

    @Test
    void returnsRecommendedBooksWithoutLogin() throws Exception {
        when(recommendedBookService.getTodayBooks()).thenReturn(
                new RecommendedBooksResponse(
                        LocalDate.of(2026, 10, 1),
                        List.of(
                                new RecommendedBookResponse(
                                        101L,
                                        "데미안",
                                        "헤르만 헤세",
                                        "https://example.com/cover.jpg"
                                )
                        )
                )
        );

        mockMvc.perform(get("/api/v1/main/recommended-books"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.generatedDate").value("2026-10-01"))
                .andExpect(jsonPath("$.data.books[0].id").value(101))
                .andExpect(jsonPath("$.data.books[0].title").value("데미안"))
                .andExpect(jsonPath("$.data.books[0].author").value("헤르만 헤세"))
                .andExpect(jsonPath("$.data.books[0].thumbnailUrl")
                        .value("https://example.com/cover.jpg"))
                .andExpect(jsonPath("$.error").isEmpty())
                .andExpect(jsonPath("$.timestamp").exists());
    }

    @Test
    void returnsEmptyListWhenNoBooksAreAvailable() throws Exception {
        when(recommendedBookService.getTodayBooks()).thenReturn(
                new RecommendedBooksResponse(
                        LocalDate.of(2026, 10, 1),
                        List.of()
                )
        );

        mockMvc.perform(get("/api/v1/main/recommended-books"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.generatedDate").value("2026-10-01"))
                .andExpect(jsonPath("$.data.books").isArray())
                .andExpect(jsonPath("$.data.books").isEmpty())
                .andExpect(jsonPath("$.error").isEmpty());
    }
}