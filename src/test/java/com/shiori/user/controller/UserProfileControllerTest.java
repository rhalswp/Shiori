package com.shiori.user.controller;

import com.shiori.auth.dto.response.NicknameCheckResponse;
import com.shiori.user.dto.request.UpdateMyProfileRequest;
import com.shiori.user.dto.request.UpdatePasswordRequest;
import com.shiori.user.dto.response.MyProfileResponse;
import com.shiori.user.dto.response.PreferenceResponse;
import com.shiori.user.entity.AuthProvider;
import com.shiori.user.entity.Gender;
import com.shiori.user.service.UserProfileService;
import com.shiori.user.dto.response.ProfileImageResponse;
import com.shiori.user.service.ProfileImageService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.mock.web.MockMultipartFile;

import java.util.List;

import static org.hamcrest.Matchers.nullValue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;

@WebMvcTest(UserProfileController.class)
@AutoConfigureMockMvc(addFilters = false)
class UserProfileControllerTest {

    private static final Long USER_ID = Long.valueOf(1);
    private static final String EMAIL = "user@example.com";

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private UserProfileService userProfileService;

    @MockitoBean
    private ProfileImageService profileImageService;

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
    void checksNicknameByUserId() throws Exception {
        when(userProfileService.checkNickname(
                USER_ID,
                "newReader"
        )).thenReturn(
                new NicknameCheckResponse(
                        true
                )
        );

        mockMvc.perform(
                        get("/api/v1/users/me/nickname/check")
                                .param("nickname", "newReader")
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.available").value(true))
                .andExpect(jsonPath("$.data.message")
                        .value("사용 가능합니다."));

        verify(userProfileService)
                .checkNickname(USER_ID, "newReader");
    }

    @Test
    void returnsMyProfile() throws Exception {
        when(userProfileService.getMyProfile(USER_ID))
                .thenReturn(profileResponse());

        mockMvc.perform(
                        get("/api/v1/users/me")
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.id").value(1))
                .andExpect(jsonPath("$.data.email").value(EMAIL))
                .andExpect(jsonPath("$.data.nickname").value("reader"))
                .andExpect(jsonPath("$.data.genres[0].name").value("문학"))
                .andExpect(jsonPath("$.data.emotions[0].name").value("동기부여"))
                .andExpect(jsonPath("$.error").value(nullValue()));

        verify(userProfileService)
                .getMyProfile(USER_ID);
    }

    @Test
    void updatesMyProfile() throws Exception {
        when(userProfileService.updateMyProfile(
                eq(USER_ID),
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
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.monthlyGoal").value(10))
                .andExpect(jsonPath("$.data.bio").value("책을 읽는 사람"))
                .andExpect(jsonPath("$.error").value(nullValue()));

        verify(userProfileService)
                .updateMyProfile(
                        eq(USER_ID),
                        any(UpdateMyProfileRequest.class)
                );
    }

    @Test
    void updatesProfileImage() throws Exception {
        MockMultipartFile file =
                new MockMultipartFile(
                        "file",
                        "profile.png",
                        "image/png",
                        "image-content".getBytes()
                );

        String imageUrl =
                "https://shiori-test"
                        + ".s3.ap-northeast-2.amazonaws.com/"
                        + "profiles/profile.png";

        when(profileImageService.update(
                USER_ID,
                file
        )).thenReturn(
                new ProfileImageResponse(imageUrl)
        );

        mockMvc.perform(
                        multipart(
                                "/api/v1/users/me/profile-image"
                        ).file(file)
                )
                .andExpect(status().isOk())
                .andExpect(
                        jsonPath("$.success")
                                .value(true)
                )
                .andExpect(
                        jsonPath("$.data.profileImageUrl")
                                .value(imageUrl)
                )
                .andExpect(
                        jsonPath("$.error")
                                .value(nullValue())
                );

        verify(profileImageService).update(
                USER_ID,
                file
        );
    }

    @Test
    void rejectsMonthlyGoalOutsideRange() throws Exception {
        mockMvc.perform(
                        patch("/api/v1/users/me")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("""
                                    {
                                      "monthlyGoal": 100
                                    }
                                    """)
                )
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.error.code").value("INVALID_INPUT"))
                .andExpect(jsonPath("$.error.fields.monthlyGoal")
                        .value("월간 독서 목표는 1~99권이어야 합니다."));
    }

    private MyProfileResponse profileResponse() {
        return new MyProfileResponse(
                USER_ID,
                EMAIL,
                "reader",
                null,
                "책을 읽는 사람",
                (short) 2000,
                Gender.NONE,
                10,
                AuthProvider.LOCAL,
                List.of(new PreferenceResponse(Long.valueOf(8), "문학")),
                List.of(new PreferenceResponse(Long.valueOf(11), "동기부여")),
                0,
                0
        );
    }

    @Test
    void updatesPassword() throws Exception {
        mockMvc.perform(
                        patch("/api/v1/users/me/password")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("""
                                {
                                  "currentPassword": "oldPassword!1",
                                  "newPassword": "newPassword!1"
                                }
                                """)
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.error").value(nullValue()));

        verify(userProfileService)
                .updatePassword(
                        eq(USER_ID),
                        any(UpdatePasswordRequest.class),
                        anyString()
                );
    }

    @Test
    void withdrawsMyAccount() throws Exception {
        mockMvc.perform(
                        delete("/api/v1/users/me")
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.error").value(nullValue()));

        verify(userProfileService)
                .withdraw(USER_ID);
    }
}