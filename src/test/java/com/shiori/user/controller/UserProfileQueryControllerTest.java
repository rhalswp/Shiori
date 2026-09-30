package com.shiori.user.controller;

import com.shiori.global.security.config.SecurityConfig;
import com.shiori.global.security.handler.RestAccessDeniedHandler;
import com.shiori.global.security.handler.RestAuthenticationEntryPoint;
import com.shiori.global.security.jwt.JwtRoleConverter;
import com.shiori.user.dto.response.UserProfileResponse;
import com.shiori.user.service.UserProfileQueryService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(UserProfileQueryController.class)
@Import(SecurityConfig.class)
class UserProfileQueryControllerTest {

    private static final Long PROFILE_USER_ID = 10L;
    private static final Long VIEWER_ID = 20L;

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private UserProfileQueryService profileQueryService;

    @MockitoBean
    private JwtDecoder jwtDecoder;

    @MockitoBean
    private RestAuthenticationEntryPoint authenticationEntryPoint;

    @MockitoBean
    private RestAccessDeniedHandler accessDeniedHandler;

    @MockitoBean
    private JwtRoleConverter jwtRoleConverter;

    @Test
    void returnsProfileForGuest() throws Exception {
        when(profileQueryService.getProfile(
                PROFILE_USER_ID,
                null
        )).thenReturn(response(false, false));

        mockMvc.perform(
                        get(
                                "/api/v1/users/{userId}",
                                PROFILE_USER_ID
                        )
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.id")
                        .value(PROFILE_USER_ID))
                .andExpect(jsonPath("$.data.nickname")
                        .value("reader"))
                .andExpect(jsonPath("$.data.profileImageUrl")
                        .value("https://example.com/profile.jpg"))
                .andExpect(jsonPath("$.data.bio")
                        .value("책을 좋아합니다."))
                .andExpect(jsonPath("$.data.followerCount")
                        .value(30))
                .andExpect(jsonPath("$.data.followingCount")
                        .value(12))
                .andExpect(jsonPath("$.data.reviewCount")
                        .value(7))
                .andExpect(jsonPath("$.data.isFollowing")
                        .value(false))
                .andExpect(jsonPath("$.data.isMe")
                        .value(false));

        verify(profileQueryService).getProfile(
                PROFILE_USER_ID,
                null
        );
    }

    @Test
    void returnsProfileForUser() throws Exception {
        when(profileQueryService.getProfile(
                PROFILE_USER_ID,
                VIEWER_ID
        )).thenReturn(response(true, false));

        mockMvc.perform(
                        get(
                                "/api/v1/users/{userId}",
                                PROFILE_USER_ID
                        )
                                .with(jwt().jwt(token ->
                                        token.subject(
                                                VIEWER_ID.toString()
                                        )
                                ))
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.isFollowing")
                        .value(true))
                .andExpect(jsonPath("$.data.isMe")
                        .value(false));

        verify(profileQueryService).getProfile(
                PROFILE_USER_ID,
                VIEWER_ID
        );
    }

    private UserProfileResponse response(
            boolean following,
            boolean mine
    ) {
        return new UserProfileResponse(
                PROFILE_USER_ID,
                "reader",
                "https://example.com/profile.jpg",
                "책을 좋아합니다.",
                30,
                12,
                7L,
                following,
                mine
        );
    }
}