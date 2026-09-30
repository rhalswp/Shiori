package com.shiori.user.controller;

import com.shiori.user.dto.response.FollowListResponse;
import com.shiori.user.dto.response.FollowUserResponse;
import com.shiori.user.service.FollowQueryService;
import com.shiori.global.security.config.SecurityConfig;
import com.shiori.global.security.handler.RestAccessDeniedHandler;
import com.shiori.global.security.handler.RestAuthenticationEntryPoint;
import com.shiori.global.security.jwt.JwtRoleConverter;
import org.springframework.context.annotation.Import;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(UserFollowQueryController.class)
@Import(SecurityConfig.class)
class UserFollowQueryControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private FollowQueryService followQueryService;

    @MockitoBean
    private JwtDecoder jwtDecoder;

    @MockitoBean
    private RestAuthenticationEntryPoint authenticationEntryPoint;

    @MockitoBean
    private RestAccessDeniedHandler accessDeniedHandler;

    @MockitoBean
    private JwtRoleConverter jwtRoleConverter;
    
    @Test
    void returnsFollowersForGuest() throws Exception {
        when(followQueryService.getFollowers(
                10L,
                null,
                PageRequest.of(0, 20)
        )).thenReturn(response(false));

        mockMvc.perform(
                        get("/api/v1/users/{userId}/followers", 10L)
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.content.length()")
                        .value(1))
                .andExpect(jsonPath("$.data.content[0].id")
                        .value(20))
                .andExpect(jsonPath(
                        "$.data.content[0].nickname"
                ).value("reader"))
                .andExpect(jsonPath(
                        "$.data.content[0].isFollowing"
                ).value(false))
                .andExpect(jsonPath("$.data.page").value(0))
                .andExpect(jsonPath("$.data.size").value(20))
                .andExpect(jsonPath("$.data.totalElements")
                        .value(1));

        verify(followQueryService).getFollowers(
                10L,
                null,
                PageRequest.of(0, 20)
        );
    }

    @Test
    void returnsFollowingsForUser() throws Exception {
        when(followQueryService.getFollowings(
                10L,
                42L,
                PageRequest.of(1, 5)
        )).thenReturn(response(true));

        mockMvc.perform(
                        get("/api/v1/users/{userId}/followings", 10L)
                                .param("page", "1")
                                .param("size", "5")
                                .with(jwt().jwt(token ->
                                        token.subject("42")
                                ))
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath(
                        "$.data.content[0].isFollowing"
                ).value(true));

        verify(followQueryService).getFollowings(
                10L,
                42L,
                PageRequest.of(1, 5)
        );
    }

    @Test
    void rejectsInvalidSize() throws Exception {
        mockMvc.perform(
                        get("/api/v1/users/{userId}/followers", 10L)
                                .param("size", "0")
                )
                .andExpect(status().isBadRequest());
    }

    private FollowListResponse response(
            boolean isFollowing
    ) {
        return new FollowListResponse(
                List.of(
                        new FollowUserResponse(
                                20L,
                                "reader",
                                "https://example.com/profile.webp",
                                isFollowing
                        )
                ),
                0,
                20,
                1,
                1,
                true,
                true
        );
    }
}