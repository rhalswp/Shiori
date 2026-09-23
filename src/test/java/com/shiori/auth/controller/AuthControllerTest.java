package com.shiori.auth.controller;

import com.shiori.auth.dto.request.EmailSendRequest;
import com.shiori.auth.dto.request.EmailVerifyRequest;
import com.shiori.auth.dto.request.LoginRequest;
import com.shiori.auth.dto.request.SignupRequest;
import com.shiori.auth.dto.response.*;
import com.shiori.auth.service.*;
import com.shiori.auth.support.RefreshTokenCookieFactory;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseCookie;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.sql.SQLException;
import java.time.Instant;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.nullValue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.shiori.global.exception.BusinessException;
import com.shiori.global.exception.ErrorCode;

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

    @MockitoBean
    private LoginService loginService;

    @MockitoBean
    private TokenReissueService tokenReissueService;

    @MockitoBean
    private RefreshTokenCookieFactory
            refreshTokenCookieFactory;

    @MockitoBean
    private LogoutService logoutService;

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
    void returnsNewAccessTokenWhenRefreshTokenIsValid()
            throws Exception {
        when(tokenReissueService.reissue(
                "refresh-token"
        )).thenReturn(
                new TokenReissueResponse(
                        "new-access-token"
                )
        );

        mockMvc.perform(
                        post("/api/v1/auth/reissue")
                                .cookie(
                                        new Cookie(
                                                "refreshToken",
                                                "refresh-token"
                                        )
                                )
                )
                .andExpect(status().isOk())
                .andExpect(
                        jsonPath("$.success")
                                .value(true)
                )
                .andExpect(
                        jsonPath("$.data.accessToken")
                                .value("new-access-token")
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
                any(EmailVerifyRequest.class),
                anyString()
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

    @Test
    void returnsTokensAndUserWhenLoginSucceeds()
            throws Exception {
        LoginResponse response = new LoginResponse(
                "access-token",
                new LoginResponse.UserInfo(
                        12L,
                        "reader",
                        null
                )
        );

        when(loginService.login(
                any(LoginRequest.class)
        )).thenReturn(
                new LoginResult(
                        response,
                        "refresh-token"
                )
        );

        when(refreshTokenCookieFactory.create(
                "refresh-token"
        )).thenReturn(
                ResponseCookie
                        .from(
                                "refreshToken",
                                "refresh-token"
                        )
                        .httpOnly(true)
                        .path("/api/v1/auth")
                        .sameSite("Lax")
                        .build()
        );

        mockMvc.perform(
                        post("/api/v1/auth/login")
                                .contentType(
                                        MediaType.APPLICATION_JSON
                                )
                                .content("""
                                {
                                  "email": "user@example.com",
                                  "password": "Password1!"
                                }
                                """)
                )
                .andExpect(status().isOk())
                .andExpect(
                        jsonPath("$.success")
                                .value(true)
                )
                .andExpect(
                        jsonPath("$.data.accessToken")
                                .value("access-token")
                )
                .andExpect(
                        jsonPath("$.data.user.id")
                                .value(12)
                )
                .andExpect(
                        jsonPath("$.data.user.nickname")
                                .value("reader")
                )
                .andExpect(
                        jsonPath(
                                "$.data.user.profileImageUrl"
                        ).value(nullValue())
                )
                .andExpect(
                        jsonPath("$.error")
                                .value(nullValue())
                )
                .andExpect(
                        header().string(
                                HttpHeaders.SET_COOKIE,
                                containsString(
                                        "refreshToken=refresh-token"
                                )
                        )
                )
                .andExpect(
                        header().string(
                                HttpHeaders.SET_COOKIE,
                                containsString("HttpOnly")
                        )
                );
    }

    @Test
    void returnsConflictWhenEmailConstraintIsViolated()
            throws Exception {
        when(signupService.signup(
                any(SignupRequest.class)
        )).thenThrow(
                uniqueConstraintViolation(
                        "ux_users_email"
                )
        );

        mockMvc.perform(
                        post("/api/v1/auth/signup")
                                .contentType(
                                        MediaType.APPLICATION_JSON
                                )
                                .content(validSignupRequest())
                )
                .andExpect(status().isConflict())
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
                                .value("DUPLICATE_EMAIL")
                )
                .andExpect(
                        jsonPath("$.error.fields.email")
                                .value(
                                        "이미 사용 중인 이메일입니다."
                                )
                );
    }

    @Test
    void returnsConflictWhenNicknameConstraintIsViolated()
            throws Exception {
        when(signupService.signup(
                any(SignupRequest.class)
        )).thenThrow(
                uniqueConstraintViolation(
                        "ux_users_nickname"
                )
        );

        mockMvc.perform(
                        post("/api/v1/auth/signup")
                                .contentType(
                                        MediaType.APPLICATION_JSON
                                )
                                .content(validSignupRequest())
                )
                .andExpect(status().isConflict())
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
                                .value("DUPLICATE_NICKNAME")
                )
                .andExpect(
                        jsonPath("$.error.fields.nickname")
                                .value(
                                        "이미 사용 중인 닉네임입니다."
                                )
                );
    }

    private DataIntegrityViolationException
    uniqueConstraintViolation(String constraintName) {
        SQLException sqlException =
                new SQLException("고유 제약 위반");

        org.hibernate.exception.ConstraintViolationException
                constraintException =
                new org.hibernate.exception.ConstraintViolationException(
                        "고유 제약 위반",
                        sqlException,
                        "insert into users",
                        constraintName
                );

        return new DataIntegrityViolationException(
                "사용자 저장 실패",
                constraintException
        );
    }

    @Test
    void deletesRefreshTokenAndCookieWhenLogoutSucceeds()
            throws Exception {
        Instant now = Instant.now();

        Jwt jwt = Jwt.withTokenValue("access-token")
                .header("alg", "HS256")
                .subject("12")
                .issuedAt(now)
                .expiresAt(now.plusSeconds(1800))
                .claim("token_type", "access")
                .build();

        JwtAuthenticationToken authentication =
                new JwtAuthenticationToken(jwt);

        when(refreshTokenCookieFactory.delete())
                .thenReturn(
                        ResponseCookie
                                .from("refreshToken", "")
                                .httpOnly(true)
                                .path("/api/v1/auth")
                                .maxAge(0)
                                .sameSite("Lax")
                                .build()
                );

        mockMvc.perform(
                        post("/api/v1/auth/logout")
                                .principal(authentication)
                )
                .andExpect(status().isOk())
                .andExpect(
                        jsonPath("$.success")
                                .value(true)
                )
                .andExpect(
                        jsonPath("$.data")
                                .value(nullValue())
                )
                .andExpect(
                        header().string(
                                HttpHeaders.SET_COOKIE,
                                containsString("refreshToken=")
                        )
                )
                .andExpect(
                        header().string(
                                HttpHeaders.SET_COOKIE,
                                containsString("Max-Age=0")
                        )
                );

        verify(logoutService).logout(12L);
    }

    @Test
    void returnsUnauthorizedWhenRefreshTokenIsMissing()
            throws Exception {
        when(tokenReissueService.reissue(null))
                .thenThrow(
                        new BusinessException(
                                ErrorCode.UNAUTHORIZED
                        )
                );

        mockMvc.perform(
                        post("/api/v1/auth/reissue")
                )
                .andExpect(status().isUnauthorized())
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
                                .value("UNAUTHORIZED")
                )
                .andExpect(
                        jsonPath("$.error.message")
                                .value("인증이 필요합니다.")
                );
    }
}