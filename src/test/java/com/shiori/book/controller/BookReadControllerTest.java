package com.shiori.book.controller;

import com.shiori.book.dto.response.BookReadResponse;
import com.shiori.book.service.BookReadCommandService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.OffsetDateTime;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(BookReadController.class)
class BookReadControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private BookReadCommandService readService;

    @MockitoBean
    private JwtDecoder jwtDecoder;

    @Test
    void marksBookAsRead() throws Exception {
        OffsetDateTime readAt =
                OffsetDateTime.parse(
                        "2026-08-24T14:00:00+09:00"
                );

        when(readService.markRead(42L, 10L))
                .thenReturn(new BookReadResponse(
                        false,
                        true,
                        readAt
                ));

        mockMvc.perform(
                        post(
                                "/api/v1/books/{bookId}/read",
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
                .andExpect(jsonPath("$.data.isWished")
                        .value(false))
                .andExpect(jsonPath("$.data.isRead")
                        .value(true))
                .andExpect(jsonPath("$.data.readAt")
                        .value(
                                "2026-08-24T14:00:00+09:00"
                        ))
                .andExpect(jsonPath("$.error")
                        .doesNotExist());

        verify(readService).markRead(
                42L,
                10L
        );
    }

    @Test
    void requiresLogin() throws Exception {
        mockMvc.perform(
                        post(
                                "/api/v1/books/{bookId}/read",
                                10L
                        )
                                .with(csrf())
                )
                .andExpect(status().isUnauthorized());

        verify(readService, never())
                .markRead(any(), any());
    }
}