package com.shiori.auth.controller;

import com.shiori.auth.dto.request.SignupRequest;
import com.shiori.auth.dto.response.SignupResponse;
import com.shiori.auth.service.EmailVerificationService;
import com.shiori.auth.service.SignupService;
import static org.hamcrest.Matchers.nullValue;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.shiori.auth.dto.request.EmailSendRequest;
import com.shiori.auth.dto.request.EmailVerifyRequest;
import com.shiori.auth.dto.response.EmailSendResponse;
import com.shiori.auth.dto.response.EmailVerifyResponse;
import com.shiori.auth.dto.response.NicknameCheckResponse;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

@WebMvcTest(AuthController.class)
@AutoConfigureMockMvc(addFilters = false)
class AuthControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private SignupService signupService;

    @MockitoBean
    private EmailVerificationService
            emailVerificationService;

    @Test
    void returnsCreatedWhenSignupSucceeds()
            throws Exception {
        when(signupService.signup(
                any(SignupRequest.class)
        )).thenReturn(
                new SignupResponse(
                        42L,
                        "reader",
                        "access-token"
                )
        );

        mockMvc.perform(
                        post("/api/v1/auth/signup")
                                .contentType(
                                        MediaType.APPLICATION_JSON
                                )
                                .content(validSignupRequest())
                )
                .andExpect(status().isCreated())
                .andExpect(
                        jsonPath("$.success")
                                .value(true)
                )
                .andExpect(
                        jsonPath("$.data.userId")
                                .value(42)
                )
                .andExpect(
                        jsonPath("$.data.nickname")
                                .value("reader")
                )
                .andExpect(
                        jsonPath("$.data.accessToken")
                                .value("access-token")
                )
                .andExpect(
                        jsonPath("$.error")
                                .value(nullValue())
                )
                .andExpect(
                        jsonPath("$.timestamp")
                                .exists()
                );
    }

    @Test
    void returnsFieldErrorWhenEmailIsInvalid()
            throws Exception {
        mockMvc.perform(
                        post("/api/v1/auth/signup")
                                .contentType(
                                        MediaType.APPLICATION_JSON
                                )
                                .content(
                                        invalidEmailSignupRequest()
                                )
                )
                .andExpect(status().isBadRequest())
                .andExpect(
                        jsonPath("$.success")
                                .value(false)
                )
                .andExpect(
                        jsonPath("$.data")
                                .value(nullValue())
                )
                .andExpect(
                        jsonPath("$.error.code")
                                .value("INVALID_INPUT")
                )
                .andExpect(
                        jsonPath("$.error.fields.email")
                                .value(
                                        "올바른 이메일 형식이 아닙니다."
                                )
                );
    }

    @Test
    void returnsExpirationWhenVerificationCodeIsSent()
            throws Exception {
        when(emailVerificationService.sendCode(
                any(EmailSendRequest.class)
        )).thenReturn(
                new EmailSendResponse(300)
        );

        mockMvc.perform(
                        post("/api/v1/auth/email/send")
                                .contentType(
                                        MediaType.APPLICATION_JSON
                                )
                                .content("""
                                    {
                                      "email": "user@example.com"
                                    }
                                    """)
                )
                .andExpect(status().isOk())
                .andExpect(
                        jsonPath("$.success")
                                .value(true)
                )
                .andExpect(
                        jsonPath("$.data.expiresIn")
                                .value(300)
                )
                .andExpect(
                        jsonPath("$.error")
                                .value(nullValue())
                );
    }

    @Test
    void returnsVerifiedWhenCodeMatches()
            throws Exception {
        when(emailVerificationService.verifyCode(
                any(EmailVerifyRequest.class)
        )).thenReturn(
                new EmailVerifyResponse(true)
        );

        mockMvc.perform(
                        post("/api/v1/auth/email/verify")
                                .contentType(
                                        MediaType.APPLICATION_JSON
                                )
                                .content("""
                                    {
                                      "email": "user@example.com",
                                      "code": "482913"
                                    }
                                    """)
                )
                .andExpect(status().isOk())
                .andExpect(
                        jsonPath("$.success")
                                .value(true)
                )
                .andExpect(
                        jsonPath("$.data.verified")
                                .value(true)
                );
    }

    @Test
    void returnsNicknameAvailability()
            throws Exception {
        when(signupService.checkNickname("reader"))
                .thenReturn(
                        new NicknameCheckResponse(true)
                );

        mockMvc.perform(
                        get("/api/v1/auth/nickname/check")
                                .param("nickname", "reader")
                )
                .andExpect(status().isOk())
                .andExpect(
                        jsonPath("$.success")
                                .value(true)
                )
                .andExpect(
                        jsonPath("$.data.available")
                                .value(true)
                );
    }

    private String validSignupRequest() {
        return """
                {
                  "email": "user@example.com",
                  "password": "Password1!",
                  "nickname": "reader",
                  "birthYear": 2000,
                  "gender": "NONE",
                  "genreIds": [1],
                  "emotionIds": [1],
                  "monthlyGoal": 5
                }
                """;
    }

    private String invalidEmailSignupRequest() {
        return """
                {
                  "email": "invalid-email",
                  "password": "Password1!",
                  "nickname": "reader",
                  "birthYear": 2000,
                  "gender": "NONE",
                  "genreIds": [1],
                  "emotionIds": [1],
                  "monthlyGoal": 5
                }
                """;
    }
}