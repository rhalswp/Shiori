package com.shiori.user.controller;

import com.shiori.user.dto.response.ReadingGoalResponse;
import com.shiori.user.service.ReadingGoalService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ReadingGoalController.class)
class ReadingGoalControllerTest {

    private static final Long USER_ID = 1L;

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ReadingGoalService readingGoalService;

    @MockitoBean
    private JwtDecoder jwtDecoder;

    @Test
    void returnsReadingGoal() throws Exception {
        when(readingGoalService.getGoal(USER_ID))
                .thenReturn(
                        new ReadingGoalResponse(
                                5,
                                3L,
                                0.6
                        )
                );

        mockMvc.perform(
                        get("/api/v1/users/me/goal")
                                .with(jwt().jwt(token ->
                                        token.subject(
                                                USER_ID.toString()
                                        )
                                ))
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.monthlyGoal")
                        .value(5))
                .andExpect(jsonPath("$.data.readCount")
                        .value(3))
                .andExpect(jsonPath("$.data.progress")
                        .value(0.6));

        verify(readingGoalService).getGoal(USER_ID);
    }

    @Test
    void requiresLogin() throws Exception {
        mockMvc.perform(
                        get("/api/v1/users/me/goal")
                )
                .andExpect(status().isUnauthorized());
    }
}