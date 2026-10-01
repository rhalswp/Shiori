package com.shiori.main.controller;

import com.shiori.global.security.config.SecurityConfig;
import com.shiori.global.security.handler.RestAccessDeniedHandler;
import com.shiori.global.security.handler.RestAuthenticationEntryPoint;
import com.shiori.global.security.jwt.JwtRoleConverter;
import com.shiori.main.service.MainRecommendedQuoteService;
import com.shiori.quote.dto.response.QuoteResponse;
import com.shiori.quote.dto.response.QuotesResponse;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(MainRecommendedQuoteController.class)
@Import(SecurityConfig.class)
class MainRecommendedQuoteControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private MainRecommendedQuoteService recommendedQuoteService;

    @MockitoBean
    private JwtDecoder jwtDecoder;

    @MockitoBean
    private JwtRoleConverter jwtRoleConverter;

    @MockitoBean
    private RestAuthenticationEntryPoint authenticationEntryPoint;

    @MockitoBean
    private RestAccessDeniedHandler accessDeniedHandler;

    @Test
    void returnsRecommendedQuotesWithoutLogin() throws Exception {
        when(recommendedQuoteService.getRecommendedQuotes()).thenReturn(
                new QuotesResponse(List.of(
                        new QuoteResponse(
                                1L,
                                10L,
                                "등록된 문장"
                        )
                ))
        );

        mockMvc.perform(get("/api/v1/main/recommended-quotes"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.quotes").isArray())
                .andExpect(jsonPath("$.data.quotes.length()").value(1))
                .andExpect(jsonPath("$.data.quotes[0].id").value(1))
                .andExpect(jsonPath("$.data.quotes[0].bookId").value(10))
                .andExpect(jsonPath("$.data.quotes[0].content")
                        .value("등록된 문장"))
                .andExpect(jsonPath("$.error").isEmpty())
                .andExpect(jsonPath("$.timestamp").exists());
    }

    @Test
    void returnsEmptyListWhenNoQuotesAreAvailable() throws Exception {
        when(recommendedQuoteService.getRecommendedQuotes()).thenReturn(
                new QuotesResponse(List.of())
        );

        mockMvc.perform(get("/api/v1/main/recommended-quotes"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.quotes").isArray())
                .andExpect(jsonPath("$.data.quotes").isEmpty())
                .andExpect(jsonPath("$.error").isEmpty());
    }
}