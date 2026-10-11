package com.shiori.sentence.controller;

import com.shiori.global.exception.BusinessException;
import com.shiori.global.exception.ErrorCode;
import com.shiori.global.security.config.SecurityConfig;
import com.shiori.global.security.handler.RestAccessDeniedHandler;
import com.shiori.global.security.handler.RestAuthenticationEntryPoint;
import com.shiori.global.security.jwt.JwtRoleConverter;
import com.shiori.sentence.dto.response.SentenceResponse;
import com.shiori.sentence.dto.response.SentencesResponse;
import com.shiori.sentence.service.BookSentenceQueryService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(BookSentenceController.class)
@Import(SecurityConfig.class)
class BookSentenceControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private BookSentenceQueryService sentenceService;

    @MockitoBean
    private JwtDecoder jwtDecoder;

    @MockitoBean
    private JwtRoleConverter jwtRoleConverter;

    @MockitoBean
    private RestAuthenticationEntryPoint authenticationEntryPoint;

    @MockitoBean
    private RestAccessDeniedHandler accessDeniedHandler;

    @Test
    void returnsSentencesForGuest() throws Exception {
        when(sentenceService.getSentences(10L))
                .thenReturn(new SentencesResponse(
                        List.of(new SentenceResponse(
                                1L,
                                "기억하고 싶은 문장",
                                new SentenceResponse.AuthorResponse(
                                        20L,
                                        "reader"
                                ),
                                new SentenceResponse.BookResponse(
                                        10L,
                                        "데미안"
                                )
                        ))
                ));

        mockMvc.perform(
                        get(
                                "/api/v1/books/{bookId}/sentences",
                                10L
                        )
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.sentences.length()")
                        .value(1))
                .andExpect(jsonPath("$.data.sentences[0].id")
                        .value(1))
                .andExpect(jsonPath("$.data.sentences[0].content")
                        .value("기억하고 싶은 문장"))
                .andExpect(jsonPath(
                        "$.data.sentences[0].author.id"
                ).value(20))
                .andExpect(jsonPath(
                        "$.data.sentences[0].author.nickname"
                ).value("reader"))
                .andExpect(jsonPath(
                        "$.data.sentences[0].book.id"
                ).value(10))
                .andExpect(jsonPath(
                        "$.data.sentences[0].book.title"
                ).value("데미안"));

        verify(sentenceService).getSentences(10L);
    }

    @Test
    void rejectsMissingBook() throws Exception {
        when(sentenceService.getSentences(10L))
                .thenThrow(new BusinessException(
                        ErrorCode.BOOK_NOT_FOUND
                ));

        mockMvc.perform(
                        get(
                                "/api/v1/books/{bookId}/sentences",
                                10L
                        )
                )
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.error.code")
                        .value("BOOK_NOT_FOUND"));
    }
}