package com.shiori.review.controller;

import com.shiori.global.exception.BusinessException;
import com.shiori.global.exception.ErrorCode;
import com.shiori.global.security.config.SecurityConfig;
import com.shiori.global.security.handler.RestAccessDeniedHandler;
import com.shiori.global.security.handler.RestAuthenticationEntryPoint;
import com.shiori.global.security.jwt.JwtRoleConverter;
import com.shiori.review.dto.response.HashtagResponse;
import com.shiori.review.dto.response.RelatedHashtagsResponse;
import com.shiori.review.service.RelatedHashtagService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.hasKey;
import static org.hamcrest.Matchers.nullValue;
import static org.mockito.Mockito.verifyNoInteractions;

import java.util.List;
import java.util.Map;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(RelatedHashtagController.class)
@Import({
        SecurityConfig.class,
        RestAuthenticationEntryPoint.class,
        RestAccessDeniedHandler.class,
        JwtRoleConverter.class
})
class RelatedHashtagControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private RelatedHashtagService service;

    @MockitoBean
    private JwtDecoder jwtDecoder;

    @Test
    void allowsGuestAccessAndReturnsTags() throws Exception {
        when(service.getRelated("인생책"))
                .thenReturn(new RelatedHashtagsResponse(
                        new HashtagResponse(1L, "인생책"),
                        List.of(new HashtagResponse(2L, "성장"))
                ));

        mockMvc.perform(
                        get("/api/v1/hashtags/related")
                                .param("name", "인생책")
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.mainTag.id").value(1))
                .andExpect(jsonPath("$.data.mainTag.name").value("인생책"))
                .andExpect(jsonPath("$.data.relatedTags.length()").value(1))
                .andExpect(jsonPath("$.data.relatedTags[0].id").value(2))
                .andExpect(jsonPath("$.data.relatedTags[0].name").value("성장"));

        verify(service).getRelated("인생책");
    }

    @Test
    void returnsEmptyResponseForUnknownTag() throws Exception {
        when(service.getRelated("없는태그"))
                .thenReturn(new RelatedHashtagsResponse(
                        null,
                        List.of()
                ));

        mockMvc.perform(
                        get("/api/v1/hashtags/related")
                                .param("name", "없는태그")
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data", hasKey("mainTag")))
                .andExpect(jsonPath("$.data.mainTag").value(nullValue()));
    }

    @Test
    void returnsFieldErrorForInvalidName() throws Exception {
        when(service.getRelated("#"))
                .thenThrow(new BusinessException(
                        ErrorCode.INVALID_INPUT,
                        Map.of(
                                "name",
                                "해시태그 이름을 1~50자로 입력해 주세요."
                        )
                ));

        mockMvc.perform(
                        get("/api/v1/hashtags/related")
                                .param("name", "#")
                )
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.error.code").value("INVALID_INPUT"))
                .andExpect(jsonPath("$.error.fields.name")
                        .value("해시태그 이름을 1~50자로 입력해 주세요."));
    }

    @Test
    void rejectsMissingNameBeforeCallingService() throws Exception {
        mockMvc.perform(get("/api/v1/hashtags/related"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.error.code").value("INVALID_INPUT"));

        verifyNoInteractions(service);
    }
}