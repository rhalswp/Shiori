package com.shiori.main.controller;

import com.shiori.global.security.config.SecurityConfig;
import com.shiori.global.security.handler.RestAccessDeniedHandler;
import com.shiori.global.security.handler.RestAuthenticationEntryPoint;
import com.shiori.global.security.jwt.JwtRoleConverter;
import com.shiori.main.dto.response.BestBookResponse;
import com.shiori.main.dto.response.BestBooksResponse;
import com.shiori.main.service.MainBestBookService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.util.List;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(MainBestBookController.class)
@Import(SecurityConfig.class)
class MainBestBookControllerTest {

    @MockitoBean
    private JwtDecoder jwtDecoder;

    @MockitoBean
    private JwtRoleConverter jwtRoleConverter;

    @MockitoBean
    private RestAuthenticationEntryPoint authenticationEntryPoint;

    @MockitoBean
    private RestAccessDeniedHandler accessDeniedHandler;

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private MainBestBookService bestBookService;

    @Test
    void returnsBestBooksByGenre() throws Exception {
        when(bestBookService.getByGenre(9L)).thenReturn(
                new BestBooksResponse(List.of(
                        new BestBookResponse(
                                101L, "데미안", "헤르만 헤세", "...",
                                new BigDecimal("8.4"), 52, 30, 18
                        )
                ))
        );

        mockMvc.perform(get("/api/v1/main/best-books")
                        .param("genreId", "9"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.books[0].id").value(101))
                .andExpect(jsonPath("$.data.books[0].averageRating").value(8.4))
                .andExpect(jsonPath("$.error").isEmpty());
    }

    @Test
    void returnsBestBooksByEmotion() throws Exception {
        when(bestBookService.getByEmotion(1L))
                .thenReturn(new BestBooksResponse(List.of()));

        mockMvc.perform(get("/api/v1/main/best-books")
                        .param("emotionId", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.books").isEmpty());
    }

    @Test
    void rejectsMissingOrMultipleFilters() throws Exception {
        mockMvc.perform(get("/api/v1/main/best-books"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.code").value("INVALID_INPUT"));

        mockMvc.perform(get("/api/v1/main/best-books")
                        .param("genreId", "9")
                        .param("emotionId", "1"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.code").value("INVALID_INPUT"));
    }
}