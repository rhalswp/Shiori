package com.shiori.sentence.controller;

import com.shiori.sentence.service.SentenceDeleteService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(SentenceController.class)
class SentenceControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private SentenceDeleteService deleteService;

    @MockitoBean
    private JwtDecoder jwtDecoder;

    @Test
    void deletesSentence() throws Exception {
        mockMvc.perform(
                        delete(
                                "/api/v1/sentences/{sentenceId}",
                                10L
                        )
                                .with(jwt().jwt(token ->
                                        token.subject("42")
                                ))
                                .with(csrf())
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success")
                        .value(true))
                .andExpect(jsonPath("$.data")
                        .doesNotExist())
                .andExpect(jsonPath("$.error")
                        .doesNotExist());

        verify(deleteService).delete(
                42L,
                10L
        );
    }

    @Test
    void requiresLogin() throws Exception {
        mockMvc.perform(
                        delete(
                                "/api/v1/sentences/{sentenceId}",
                                10L
                        )
                                .with(csrf())
                )
                .andExpect(status().isUnauthorized());

        verify(deleteService, never()).delete(
                any(),
                any()
        );
    }
}