package com.shiori.notification.controller;

import com.shiori.notification.dto.response.NotificationListResponse;
import com.shiori.notification.dto.response.UnreadNotificationCountResponse;
import com.shiori.notification.service.NotificationService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.MediaType;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.hamcrest.Matchers.nullValue;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(NotificationController.class)
@AutoConfigureMockMvc(addFilters = false)
class NotificationControllerTest {

    private static final Long USER_ID = Long.valueOf(1);

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private NotificationService notificationService;

    @MockitoBean
    private JwtDecoder jwtDecoder;

    @BeforeEach
    void setUpJwt() {
        Jwt jwt = Jwt.withTokenValue("test-token")
                .header("alg", "none")
                .subject(USER_ID.toString())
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

    @Test
    void getsNotifications() throws Exception {
        when(notificationService.getNotifications(
                USER_ID,
                PageRequest.of(0, 20)
        )).thenReturn(
                new NotificationListResponse(
                        List.of(),
                        0,
                        20,
                        false
                )
        );

        mockMvc.perform(
                        get("/api/v1/users/me/notifications")
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.notifications").isArray())
                .andExpect(jsonPath("$.data.page").value(0))
                .andExpect(jsonPath("$.data.size").value(20))
                .andExpect(jsonPath("$.data.hasNext").value(false));

        verify(notificationService)
                .getNotifications(
                        USER_ID,
                        PageRequest.of(0, 20)
                );
    }

    @Test
    void getsUnreadNotificationCount() throws Exception {
        when(notificationService.getUnreadCount(USER_ID))
                .thenReturn(
                        new UnreadNotificationCountResponse(3)
                );

        mockMvc.perform(
                        get(
                                "/api/v1/users/me/notifications/unread-count"
                        )
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.unreadCount").value(3));

        verify(notificationService)
                .getUnreadCount(USER_ID);
    }

    @Test
    void marksAllNotificationsAsRead() throws Exception {
        mockMvc.perform(
                        patch(
                                "/api/v1/users/me/notifications/read-all"
                        )
                                .contentType(MediaType.APPLICATION_JSON)
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data").value(nullValue()));

        verify(notificationService)
                .markAllAsRead(USER_ID);
    }
}