package com.shiori.book.controller;

import com.shiori.book.service.BookReportQueryService;
import com.shiori.global.exception.BusinessException;
import com.shiori.global.exception.ErrorCode;
import com.shiori.global.security.config.SecurityConfig;
import com.shiori.global.security.handler.RestAccessDeniedHandler;
import com.shiori.global.security.handler.RestAuthenticationEntryPoint;
import com.shiori.global.security.jwt.JwtRoleConverter;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static com.shiori.book.support.BookReportFixtures.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(BookReportController.class)
@Import(SecurityConfig.class)
class BookReportControllerTest {

    @Autowired private MockMvc mockMvc;
    @MockitoBean private BookReportQueryService reportService;
    @MockitoBean private JwtDecoder jwtDecoder;
    @MockitoBean private JwtRoleConverter jwtRoleConverter;
    @MockitoBean private RestAuthenticationEntryPoint authenticationEntryPoint;
    @MockitoBean private RestAccessDeniedHandler accessDeniedHandler;

    @Test
    void returnsReportWithoutAuthentication() throws Exception {
        when(reportService.findReport(10L)).thenReturn(reactionReport());
        mockMvc.perform(get("/api/v1/books/10/report"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.pages[0]").value("READER_REACTION"))
                .andExpect(jsonPath("$.data.readerReaction.averageRating").value(8))
                .andExpect(jsonPath("$.data.aiSummary").isEmpty());
    }

    @Test
    void returnsSingleCollectingPageWhenNoDataExists() throws Exception {
        when(reportService.findReport(10L)).thenReturn(emptyReport());
        mockMvc.perform(get("/api/v1/books/10/report"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.pages.length()").value(1))
                .andExpect(jsonPath("$.data.pages[0]").value("DATA_COLLECTING"));
    }

    @Test
    void returnsBookNotFoundForUnknownBook() throws Exception {
        when(reportService.findReport(10L)).thenThrow(new BusinessException(ErrorCode.BOOK_NOT_FOUND));
        mockMvc.perform(get("/api/v1/books/10/report"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error.code").value("BOOK_NOT_FOUND"));
    }
}
