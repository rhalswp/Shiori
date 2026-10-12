package com.shiori.sentence.controller;

import tools.jackson.databind.ObjectMapper;
import com.shiori.sentence.dto.request.SentenceCreateRequest;
import com.shiori.sentence.dto.response.SentenceCreateResponse;
import com.shiori.sentence.service.SentenceCreateService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(MySentenceController.class)
class MySentenceControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private SentenceCreateService sentenceService;

    @MockitoBean
    private JwtDecoder jwtDecoder;

    @Test
    void createsSentence() throws Exception {
        SentenceCreateRequest request =
                new SentenceCreateRequest(
                        "새는 알에서 나오려고 투쟁한다",
                        101L
                );

        when(sentenceService.create(
                eq(42L),
                any(SentenceCreateRequest.class)
        )).thenReturn(
                new SentenceCreateResponse(301L)
        );

        mockMvc.perform(
                        post(
                                "/api/v1/users/me/sentences"
                        )
                                .with(jwt().jwt(token ->
                                        token.subject("42")
                                ))
                                .with(csrf())
                                .contentType(
                                        MediaType.APPLICATION_JSON
                                )
                                .content(
                                        objectMapper
                                                .writeValueAsString(
                                                        request
                                                )
                                )
                )
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success")
                        .value(true))
                .andExpect(jsonPath("$.data.id")
                        .value(301L))
                .andExpect(jsonPath("$.error")
                        .doesNotExist());

        verify(sentenceService).create(
                eq(42L),
                any(SentenceCreateRequest.class)
        );
    }

    @Test
    void requiresLogin() throws Exception {
        SentenceCreateRequest request =
                new SentenceCreateRequest(
                        "좋은 문장",
                        101L
                );

        mockMvc.perform(
                        post(
                                "/api/v1/users/me/sentences"
                        )
                                .with(csrf())
                                .contentType(
                                        MediaType.APPLICATION_JSON
                                )
                                .content(
                                        objectMapper
                                                .writeValueAsString(
                                                        request
                                                )
                                )
                )
                .andExpect(status().isUnauthorized());

        verify(sentenceService, never())
                .create(any(), any());
    }

    @Test
    void rejectsBlankContent() throws Exception {
        SentenceCreateRequest request =
                new SentenceCreateRequest(
                        "   ",
                        101L
                );

        performInvalidRequest(request);
    }

    @Test
    void rejectsLongContent() throws Exception {
        SentenceCreateRequest request =
                new SentenceCreateRequest(
                        "가".repeat(51),
                        101L
                );

        performInvalidRequest(request);
    }

    @Test
    void rejectsMissingBook() throws Exception {
        SentenceCreateRequest request =
                new SentenceCreateRequest(
                        "좋은 문장",
                        null
                );

        performInvalidRequest(request);
    }

    private void performInvalidRequest(
            SentenceCreateRequest request
    ) throws Exception {
        mockMvc.perform(
                        post(
                                "/api/v1/users/me/sentences"
                        )
                                .with(jwt().jwt(token ->
                                        token.subject("42")
                                ))
                                .with(csrf())
                                .contentType(
                                        MediaType.APPLICATION_JSON
                                )
                                .content(
                                        objectMapper
                                                .writeValueAsString(
                                                        request
                                                )
                                )
                )
                .andExpect(status().isBadRequest());

        verify(sentenceService, never())
                .create(any(), any());
    }
}