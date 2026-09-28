package com.shiori.user.controller;

import com.shiori.user.dto.response.FollowResponse;
import com.shiori.user.service.FollowService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(UserFollowController.class)
class UserFollowControllerTest {

    private static final Long FOLLOWER_ID = 1L;
    private static final Long FOLLOWING_ID = 2L;

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private FollowService followService;

    @MockitoBean
    private JwtDecoder jwtDecoder;

    @Test
    void followsUser() throws Exception {
        when(followService.follow(
                FOLLOWER_ID,
                FOLLOWING_ID
        )).thenReturn(
                new FollowResponse(
                        true,
                        31
                )
        );

        mockMvc.perform(
                        post(
                                "/api/v1/users/{userId}/follow",
                                FOLLOWING_ID
                        )
                                .with(jwt().jwt(token ->
                                        token.subject(
                                                FOLLOWER_ID.toString()
                                        )
                                ))
                                .with(csrf())
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success")
                        .value(true))
                .andExpect(jsonPath("$.data.isFollowing")
                        .value(true))
                .andExpect(jsonPath("$.data.followerCount")
                        .value(31))
                .andExpect(jsonPath("$.error")
                        .doesNotExist());

        verify(followService).follow(
                FOLLOWER_ID,
                FOLLOWING_ID
        );
    }

    @Test
    void unfollowsUser() throws Exception {
        when(followService.unfollow(
                FOLLOWER_ID,
                FOLLOWING_ID
        )).thenReturn(
                new FollowResponse(
                        false,
                        30
                )
        );

        mockMvc.perform(
                        delete(
                                "/api/v1/users/{userId}/follow",
                                FOLLOWING_ID
                        )
                                .with(jwt().jwt(token ->
                                        token.subject(
                                                FOLLOWER_ID.toString()
                                        )
                                ))
                                .with(csrf())
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success")
                        .value(true))
                .andExpect(jsonPath("$.data.isFollowing")
                        .value(false))
                .andExpect(jsonPath("$.data.followerCount")
                        .value(30))
                .andExpect(jsonPath("$.error")
                        .doesNotExist());

        verify(followService).unfollow(
                FOLLOWER_ID,
                FOLLOWING_ID
        );
    }

    @Test
    void rejectsUnauthenticatedFollow() throws Exception {
        mockMvc.perform(
                        post(
                                "/api/v1/users/{userId}/follow",
                                FOLLOWING_ID
                        )
                                .with(csrf())
                )
                .andExpect(status().isUnauthorized());
    }
}