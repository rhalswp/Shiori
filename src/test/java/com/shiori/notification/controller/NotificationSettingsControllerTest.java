package com.shiori.notification.controller;

import com.shiori.notification.dto.request.UpdateNotificationSettingsRequest;
import com.shiori.notification.dto.response.NotificationSettingsResponse;
import com.shiori.notification.service.NotificationSettingsService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.nullValue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(NotificationSettingsController.class)
@AutoConfigureMockMvc
class NotificationSettingsControllerTest {

    private static final Long USER_ID = 1L;

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private NotificationSettingsService notificationSettingsService;

    @MockitoBean
    private JwtDecoder jwtDecoder;

    @Test
    void getsNotificationSettings() throws Exception {
        when(notificationSettingsService.getNotificationSettings(USER_ID))
                .thenReturn(settingsResponse());

        mockMvc.perform(
                        get("/api/v1/users/me/notification-settings")
                                .with(jwt().jwt(token ->
                                        token.subject(USER_ID.toString())
                                ))
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.likeEnabled").value(true))
                .andExpect(jsonPath("$.data.commentEnabled").value(true))
                .andExpect(jsonPath("$.data.replyEnabled").value(true))
                .andExpect(jsonPath("$.data.followEnabled").value(true))
                .andExpect(jsonPath("$.data.newReviewEnabled").value(true))
                .andExpect(jsonPath("$.error").value(nullValue()));

        verify(notificationSettingsService)
                .getNotificationSettings(USER_ID);
    }

    @Test
    void updatesNotificationSettings() throws Exception {
        when(
                notificationSettingsService.updateNotificationSettings(
                        eq(USER_ID),
                        any(UpdateNotificationSettingsRequest.class)
                )
        ).thenReturn(
                new NotificationSettingsResponse(
                        false,
                        true,
                        true,
                        true,
                        true
                )
        );

        mockMvc.perform(
                        patch("/api/v1/users/me/notification-settings")
                                .with(jwt().jwt(token ->
                                        token.subject(USER_ID.toString())
                                ))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("""
                                    {
                                      "likeEnabled": false,
                                      "commentEnabled": true,
                                      "replyEnabled": true,
                                      "followEnabled": true,
                                      "newReviewEnabled": true
                                    }
                                    """)
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.likeEnabled").value(false))
                .andExpect(jsonPath("$.data.commentEnabled").value(true))
                .andExpect(jsonPath("$.error").value(nullValue()));

        verify(notificationSettingsService)
                .updateNotificationSettings(
                        eq(USER_ID),
                        any(UpdateNotificationSettingsRequest.class)
                );
    }

    private NotificationSettingsResponse settingsResponse() {
        return new NotificationSettingsResponse(
                true,
                true,
                true,
                true,
                true
        );
    }
}