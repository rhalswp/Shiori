package com.shiori.main.controller;

import com.shiori.global.security.config.SecurityConfig;
import com.shiori.global.security.handler.RestAccessDeniedHandler;
import com.shiori.global.security.handler.RestAuthenticationEntryPoint;
import com.shiori.global.security.jwt.JwtRoleConverter;
import com.shiori.main.service.MainSentenceService;
import com.shiori.sentence.dto.response.SentenceResponse;
import com.shiori.sentence.dto.response.SentencesResponse;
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

@WebMvcTest(MainSentenceController.class)
@Import(SecurityConfig.class)
class MainSentenceControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private MainSentenceService sentenceService;

    @MockitoBean
    private JwtDecoder jwtDecoder;

    @MockitoBean
    private JwtRoleConverter jwtRoleConverter;

    @MockitoBean
    private RestAuthenticationEntryPoint authenticationEntryPoint;

    @MockitoBean
    private RestAccessDeniedHandler accessDeniedHandler;

    @Test
    void returnsSentencesWithoutLogin() throws Exception {
        when(sentenceService.getSentences()).thenReturn(
                new SentencesResponse(List.of(
                        new SentenceResponse(
                                1L,
                                "등록된 문장",
                                new SentenceResponse.AuthorResponse(
                                        42L,
                                        "reader"
                                ),
                                new SentenceResponse.BookResponse(
                                        10L,
                                        "테스트 도서"
                                )
                        )
                ))
        );

        mockMvc.perform(get("/api/v1/main/sentences"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.sentences").isArray())
                .andExpect(jsonPath("$.data.sentences.length()").value(1))
                .andExpect(jsonPath("$.data.sentences[0].id").value(1))
                .andExpect(jsonPath("$.data.sentences[0].content")
                        .value("등록된 문장"))
                .andExpect(jsonPath("$.data.sentences[0].author.id")
                        .value(42))
                .andExpect(jsonPath("$.data.sentences[0].author.nickname")
                        .value("reader"))
                .andExpect(jsonPath("$.data.sentences[0].book.id")
                        .value(10))
                .andExpect(jsonPath("$.data.sentences[0].book.title")
                        .value("테스트 도서"))
                .andExpect(jsonPath("$.data.sentences[0].bookId")
                        .doesNotExist())
                .andExpect(jsonPath("$.error").isEmpty())
                .andExpect(jsonPath("$.timestamp").exists());
    }

    @Test
    void returnsEmptyListWhenNoSentencesAreAvailable() throws Exception {
        when(sentenceService.getSentences()).thenReturn(
                new SentencesResponse(List.of())
        );

        mockMvc.perform(get("/api/v1/main/sentences"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.sentences").isArray())
                .andExpect(jsonPath("$.data.sentences").isEmpty())
                .andExpect(jsonPath("$.error").isEmpty());
    }
}