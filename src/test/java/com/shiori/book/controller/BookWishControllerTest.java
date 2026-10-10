package com.shiori.book.controller;

import com.shiori.book.service.BookWishService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.Mockito.verify;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(BookWishController.class)
class BookWishControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private BookWishService bookWishService;

    @MockitoBean
    private JwtDecoder jwtDecoder;

    @Test
    void savesWish() throws Exception {
        mockMvc.perform(
                        post("/api/v1/books/10/wish")
                                .with(jwt().jwt(token ->
                                        token.subject("42")
                                ))
                                .with(csrf())
                )
                .andExpect(status().isNoContent())
                .andExpect(content().string(""));

        verify(bookWishService).save(
                42L,
                10L
        );
    }

    @Test
    void removesWish() throws Exception {
        mockMvc.perform(
                        delete("/api/v1/books/10/wish")
                                .with(jwt().jwt(token ->
                                        token.subject("42")
                                ))
                                .with(csrf())
                )
                .andExpect(status().isNoContent())
                .andExpect(content().string(""));

        verify(bookWishService).remove(
                42L,
                10L
        );
    }

    @Test
    void requiresLogin() throws Exception {
        mockMvc.perform(
                        post("/api/v1/books/10/wish")
                                .with(csrf())
                )
                .andExpect(status().isUnauthorized());
    }
}