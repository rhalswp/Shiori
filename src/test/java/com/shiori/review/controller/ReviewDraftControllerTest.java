package com.shiori.review.controller;

import com.shiori.review.dto.request.ReviewWriteRequest;
import com.shiori.review.dto.response.ReviewCreateResponse;
import com.shiori.review.entity.ReviewStatus;
import com.shiori.review.service.DraftService;
import com.shiori.review.service.ReviewPublishService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ReviewDraftController.class)
class ReviewDraftControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private DraftService draftService;

    @MockitoBean
    private ReviewPublishService publishService;

    @MockitoBean
    private JwtDecoder jwtDecoder;

    @Test
    void createsDraft() throws Exception {
        when(draftService.create(
                any(Long.class),
                any(ReviewWriteRequest.class)
        )).thenReturn(620L);

        mockMvc.perform(
                        post("/api/v1/reviews")
                                .with(
                                        jwt().jwt(token ->
                                                token.subject("42")
                                                        .claim(
                                                                "role",
                                                                "USER"
                                                        )
                                        )
                                )
                                .contentType(
                                        MediaType.APPLICATION_JSON
                                )
                                .content(draftRequest())
                )
                .andExpect(status().isCreated())
                .andExpect(
                        jsonPath("$.success")
                                .value(true)
                )
                .andExpect(
                        jsonPath("$.data.id")
                                .value(620)
                )
                .andExpect(
                        jsonPath("$.data.status")
                                .value("DRAFT")
                );

        verify(draftService).create(
                eq(42L),
                any(ReviewWriteRequest.class)
        );
    }

    @Test
    void publishesReview() throws Exception {
        when(publishService.publish(
                any(Long.class),
                any(ReviewWriteRequest.class)
        )).thenReturn(
                new ReviewCreateResponse(
                        621L,
                        ReviewStatus.PUBLISHED
                )
        );

        mockMvc.perform(
                        post("/api/v1/reviews")
                                .with(
                                        jwt().jwt(token ->
                                                token.subject("42")
                                                        .claim(
                                                                "role",
                                                                "USER"
                                                        )
                                        )
                                )
                                .contentType(
                                        MediaType.APPLICATION_JSON
                                )
                                .content(publishRequest())
                )
                .andExpect(status().isCreated())
                .andExpect(
                        jsonPath("$.success")
                                .value(true)
                )
                .andExpect(
                        jsonPath("$.data.id")
                                .value(621)
                )
                .andExpect(
                        jsonPath("$.data.status")
                                .value("PUBLISHED")
                );

        verify(publishService).publish(
                eq(42L),
                any(ReviewWriteRequest.class)
        );
    }

    @Test
    void requiresAuthentication()
            throws Exception {
        mockMvc.perform(
                        post("/api/v1/reviews")
                                .with(csrf())
                                .contentType(
                                        MediaType.APPLICATION_JSON
                                )
                                .content(draftRequest())
                )
                .andExpect(
                        status().isUnauthorized()
                );
    }

    @Test
    void requiresStatus() throws Exception {
        mockMvc.perform(
                        post("/api/v1/reviews")
                                .with(
                                        jwt().jwt(token ->
                                                token.subject("42")
                                                        .claim(
                                                                "role",
                                                                "USER"
                                                        )
                                        )
                                )
                                .contentType(
                                        MediaType.APPLICATION_JSON
                                )
                                .content("""
                                        {
                                          "title": "제목",
                                          "content": "본문"
                                        }
                                        """)
                )
                .andExpect(status().isBadRequest())
                .andExpect(
                        jsonPath("$.error.code")
                                .value("INVALID_INPUT")
                )
                .andExpect(
                        jsonPath(
                                "$.error.fields.status"
                        ).exists()
                );
    }

    private String draftRequest() {
        return """
                {
                  "title": "작성 중인 제목",
                  "content": "작성 중인 본문",
                  "bookId": null,
                  "isbn": null,
                  "rating": null,
                  "emotionIds": [],
                  "hashtags": [],
                  "imageIds": [],
                  "thumbnailImageId": null,
                  "status": "DRAFT"
                }
                """;
    }

    private String publishRequest() {
        return """
                {
                  "title": "발행 제목",
                  "content": "발행 본문",
                  "bookId": 2,
                  "isbn": null,
                  "rating": 8,
                  "emotionIds": [3],
                  "hashtags": ["소설"],
                  "imageIds": [],
                  "thumbnailImageId": null,
                  "status": "PUBLISHED"
                }
                """;
    }
}