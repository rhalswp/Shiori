package com.shiori.user.controller;

import com.shiori.global.exception.BusinessException;
import com.shiori.global.exception.ErrorCode;
import com.shiori.global.security.config.SecurityConfig;
import com.shiori.global.security.handler.RestAccessDeniedHandler;
import com.shiori.global.security.handler.RestAuthenticationEntryPoint;
import com.shiori.global.security.jwt.JwtRoleConverter;
import com.shiori.user.service.UserReportQueryService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.Optional;

import static com.shiori.user.support.UserReportFixtures.*;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(UserReportController.class)
@Import({SecurityConfig.class, RestAuthenticationEntryPoint.class, RestAccessDeniedHandler.class})
class UserReportControllerTest {

    @Autowired private MockMvc mockMvc;
    @MockitoBean private UserReportQueryService service;
    @MockitoBean private JwtDecoder jwtDecoder;
    @MockitoBean private JwtRoleConverter jwtRoleConverter;

    @Test
    void requiresAuthentication() throws Exception {
        mockMvc.perform(get("/api/v1/users/20/report")).andExpect(status().isUnauthorized());
        verifyNoInteractions(service);
    }

    @Test
    void allowsLoggedInMemberToReadAnotherMembersReport() throws Exception {
        when(service.findReport(20L)).thenReturn(Optional.of(report()));
        mockMvc.perform(get("/api/v1/users/20/report").with(jwt().jwt(value -> value.subject("99"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.reviewSample").value(5))
                .andExpect(jsonPath("$.data.pages[0]").value("READING_PATTERN"))
                .andExpect(jsonPath("$.data.aiComment").isEmpty());
    }

    @Test
    void returns204WithoutBodyForInsufficientReviews() throws Exception {
        when(service.findReport(20L)).thenReturn(Optional.empty());
        mockMvc.perform(get("/api/v1/users/20/report").with(jwt()))
                .andExpect(status().isNoContent()).andExpect(content().string(""));
    }

    @Test
    void returns404ForUnknownUser() throws Exception {
        when(service.findReport(20L)).thenThrow(new BusinessException(ErrorCode.USER_NOT_FOUND));
        mockMvc.perform(get("/api/v1/users/20/report").with(jwt()))
                .andExpect(status().isNotFound()).andExpect(jsonPath("$.error.code").value("USER_NOT_FOUND"));
    }
}
