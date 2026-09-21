package com.shiori.user.controller;

import com.shiori.user.dto.request.UpdateMyProfileRequest;
import com.shiori.user.dto.response.MyProfileResponse;
import com.shiori.user.dto.response.PreferenceResponse;
import com.shiori.user.entity.AuthProvider;
import com.shiori.user.entity.Gender;
import com.shiori.user.service.UserProfileService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;

import java.util.List;

import static org.hamcrest.Matchers.nullValue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultHandlers.print;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.securityContext;

@WebMvcTest(UserProfileController.class)
@AutoConfigureMockMvc(addFilters = false)
class UserProfileControllerTest {

    private static final String EMAIL = "user@example.com";

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private UserProfileService userProfileService;

    @MockitoBean
    private JwtDecoder jwtDecoder;

    @Test
    void returnsMyProfile() throws Exception {
        when(userProfileService.getMyProfile(EMAIL))
                .thenReturn(profileResponse());

        mockMvc.perform(
                        get("/api/v1/users/me")
                )
                .andDo(print())
                .andExpect(status().isOk())
                .andExpect(
                        jsonPath("$.success")
                                .value(true)
                )
                .andExpect(
                        jsonPath("$.data.id")
                                .value(1)
                )
                .andExpect(
                        jsonPath("$.data.email")
                                .value("user@example.com")
                )
                .andExpect(
                        jsonPath("$.data.nickname")
                                .value("reader")
                )
                .andExpect(
                        jsonPath("$.data.genres[0].name")
                                .value("문학")
                )
                .andExpect(
                        jsonPath("$.data.emotions[0].name")
                                .value("동기부여")
                )
                .andExpect(
                        jsonPath("$.error")
                                .value(nullValue())
                );

        verify(userProfileService)
                .getMyProfile(EMAIL);
    }

    @Test
    void updatesMyProfile() throws Exception {
        when(userProfileService.updateMyProfile(
                eq(EMAIL),
                any(UpdateMyProfileRequest.class)
        )).thenReturn(profileResponse());

        mockMvc.perform(
                        patch("/api/v1/users/me")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("""
                                    {
                                      "nickname": "reader",
                                      "bio": "책을 읽는 사람",
                                      "monthlyGoal": 10,
                                      "genreIds": [8],
                                      "emotionIds": [11]
                                    }
                                    """)
                )
                .andDo(print())
                .andExpect(status().isOk())
                .andExpect(
                        jsonPath("$.success")
                                .value(true)
                )
                .andExpect(
                        jsonPath("$.data.monthlyGoal")
                                .value(10)
                )
                .andExpect(
                        jsonPath("$.data.bio")
                                .value("책을 읽는 사람")
                )
                .andExpect(
                        jsonPath("$.error")
                                .value(nullValue())
                );

        verify(userProfileService)
                .updateMyProfile(
                        eq(EMAIL),
                        any(UpdateMyProfileRequest.class)
                );
    }

    @Test
    void rejectsMonthlyGoalOutsideRange() throws Exception {
        mockMvc.perform(
                        patch("/api/v1/users/me")
                                .with(authenticatedAs(EMAIL))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("""
                                    {
                                      "monthlyGoal": 100
                                    }
                                    """)
                )
                .andExpect(status().isBadRequest())
                .andExpect(
                        jsonPath("$.success")
                                .value(false)
                )
                .andExpect(
                        jsonPath("$.error.code")
                                .value("INVALID_INPUT")
                )
                .andExpect(
                        jsonPath("$.error.fields.monthlyGoal")
                                .value("월간 독서 목표는 1~99권이어야 합니다.")
                );
    }

    private RequestPostProcessor authenticatedAs(String email) {
        Jwt jwt = Jwt.withTokenValue("test-token")
                .header("alg", "none")
                .subject(email)
                .build();

        JwtAuthenticationToken authentication =
                new JwtAuthenticationToken(jwt);

        SecurityContext context =
                SecurityContextHolder.createEmptyContext();

        context.setAuthentication(authentication);

        return securityContext(context);
    }

    private MyProfileResponse profileResponse() {
        return new MyProfileResponse(
                1L,
                "user@example.com",
                "reader",
                null,
                "책을 읽는 사람",
                (short) 2000,
                Gender.NONE,
                10,
                AuthProvider.LOCAL,
                List.of(
                        new PreferenceResponse(8L, "문학")
                ),
                List.of(
                        new PreferenceResponse(11L, "동기부여")
                ),
                0,
                0
        );
    }

    @BeforeEach
    void setUpJwt() {
        Jwt jwt = Jwt.withTokenValue("test-token")
                .header("alg", "none")
                .subject(EMAIL)
                .build();

        JwtAuthenticationToken authentication =
                new JwtAuthenticationToken(jwt);

        SecurityContext context =
                SecurityContextHolder.createEmptyContext();

        context.setAuthentication(authentication);

        SecurityContextHolder.setContext(context);
    }

    @AfterEach
    void clearJwt() {
        SecurityContextHolder.clearContext();
    }

}
