package com.shiori.main.controller;

import com.shiori.global.security.config.SecurityConfig;
import com.shiori.global.security.handler.RestAccessDeniedHandler;
import com.shiori.global.security.handler.RestAuthenticationEntryPoint;
import com.shiori.global.security.jwt.JwtRoleConverter;
import com.shiori.main.dto.response.MainHeroCommonResponse;
import com.shiori.main.service.MainHeroService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(MainHeroController.class)
@Import(SecurityConfig.class)
class MainHeroControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private MainHeroService heroService;

    @MockitoBean
    private JwtDecoder jwtDecoder;

    @MockitoBean
    private JwtRoleConverter jwtRoleConverter;

    @MockitoBean
    private RestAuthenticationEntryPoint authenticationEntryPoint;

    @MockitoBean
    private RestAccessDeniedHandler accessDeniedHandler;

    @Test
    void returnsCommonHeroWithoutLogin() throws Exception {
        MainHeroCommonResponse.BookSummary book =
                new MainHeroCommonResponse.BookSummary(
                        101L, "데미안", "헤르만 헤세", "cover.jpg"
                );

        when(heroService.getCommonResponse()).thenReturn(
                new MainHeroCommonResponse(
                        book,
                        new MainHeroCommonResponse.ThemedBook(
                                5L, "설렘", book
                        ),
                        null
                )
        );

        mockMvc.perform(get("/api/v1/main/hero/common"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.recentlyRead.id").value(101))
                .andExpect(jsonPath("$.data.emotion.themeName").value("설렘"))
                .andExpect(jsonPath("$.data.genre").isEmpty())
                .andExpect(jsonPath("$.error").isEmpty());
    }
}