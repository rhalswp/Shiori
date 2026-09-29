package com.shiori.main.controller;

import com.shiori.book.entity.Book;
import com.shiori.global.security.config.SecurityConfig;
import com.shiori.global.security.handler.RestAccessDeniedHandler;
import com.shiori.global.security.handler.RestAuthenticationEntryPoint;
import com.shiori.global.security.jwt.JwtRoleConverter;
import com.shiori.main.entity.RecommendationStrategy;
import com.shiori.main.entity.UserRecommendation;
import com.shiori.main.service.RecommendationQueryService;
import com.shiori.user.entity.User;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Optional;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(MainHeroPersonalController.class)
@Import({
        SecurityConfig.class,
        RestAuthenticationEntryPoint.class,
        RestAccessDeniedHandler.class
})
class MainHeroPersonalControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private RecommendationQueryService queryService;

    @MockitoBean
    private JwtDecoder jwtDecoder;

    @MockitoBean
    private JwtRoleConverter jwtRoleConverter;

    @Test
    void returnsPersonalBookForLoggedInUser() throws Exception {
        User user = mock(User.class);
        Book book = mock(Book.class);
        when(book.getId()).thenReturn(10L);
        when(book.getTitle()).thenReturn("데미안");
        when(book.getAuthor()).thenReturn("헤르만 헤세");

        UserRecommendation recommendation = UserRecommendation.create(
                user,
                book,
                new BigDecimal("0.7500"),
                RecommendationStrategy.PERSONAL,
                OffsetDateTime.now(ZoneOffset.UTC)
        );
        when(queryService.findHeroRecommendation(7L))
                .thenReturn(Optional.of(recommendation));

        mockMvc.perform(
                        get("/api/v1/main/hero/personal")
                                .with(jwt().jwt(token -> token.subject("7")))
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.strategy").value("PERSONAL"))
                .andExpect(jsonPath("$.data.book.id").value(10))
                .andExpect(jsonPath("$.data.book.title").value("데미안"));
    }

    @Test
    void rejectsGuestRequest() throws Exception {
        mockMvc.perform(get("/api/v1/main/hero/personal"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error.code").value("UNAUTHORIZED"));
    }
}