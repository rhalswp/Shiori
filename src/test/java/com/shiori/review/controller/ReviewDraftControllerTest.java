package com.shiori.review.controller;

import com.shiori.review.dto.request.ReviewWriteRequest;
import com.shiori.review.dto.response.DraftListResponse;
import com.shiori.review.dto.response.DraftSummaryResponse;
import com.shiori.review.dto.response.ReviewCreateResponse;
import com.shiori.review.entity.ReviewStatus;
import com.shiori.review.service.DraftService;
import com.shiori.review.service.ReviewDraftQueryService;
import com.shiori.review.service.ReviewPublishService;
import com.shiori.review.service.ReviewUpdateService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.OffsetDateTime;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;

@WebMvcTest(ReviewDraftController.class)
class ReviewDraftControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private DraftService draftService;

    @MockitoBean
    private ReviewPublishService publishService;

    @MockitoBean
    private ReviewUpdateService updateService;

    @MockitoBean
    private ReviewDraftQueryService queryService;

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
                                .with(jwt().jwt(token ->
                                        token.subject("42")
                                                .claim(
                                                        "role",
                                                        "USER"
                                                )
                                ))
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
                                .with(jwt().jwt(token ->
                                        token.subject("42")
                                                .claim(
                                                        "role",
                                                        "USER"
                                                )
                                ))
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
    void updatesReview() throws Exception {
        when(updateService.update(
                eq(42L),
                eq(621L),
                any(ReviewWriteRequest.class)
        )).thenReturn(
                new ReviewCreateResponse(
                        621L,
                        ReviewStatus.PUBLISHED
                )
        );

        mockMvc.perform(
                        put(
                                "/api/v1/reviews/{reviewId}",
                                621L
                        )
                                .with(jwt().jwt(token ->
                                        token.subject("42")
                                                .claim(
                                                        "role",
                                                        "USER"
                                                )
                                ))
                                .contentType(
                                        MediaType.APPLICATION_JSON
                                )
                                .content(publishRequest())
                )
                .andExpect(status().isOk())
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

        verify(updateService).update(
                eq(42L),
                eq(621L),
                any(ReviewWriteRequest.class)
        );
    }

    @Test
    void returnsDrafts() throws Exception {
        OffsetDateTime updatedAt =
                OffsetDateTime.parse(
                        "2026-09-24T10:00:00+09:00"
                );

        DraftListResponse response =
                new DraftListResponse(
                        List.of(
                                new DraftSummaryResponse(
                                        12L,
                                        "작성 중인 리뷰",
                                        "데미안",
                                        updatedAt
                                )
                        ),
                        0,
                        20,
                        21,
                        2,
                        true,
                        false
                );

        when(queryService.getMyDrafts(
                42L,
                0,
                20
        )).thenReturn(response);

        mockMvc.perform(
                        get("/api/v1/reviews/drafts")
                                .with(jwt().jwt(token ->
                                        token.subject("42")
                                                .claim(
                                                        "role",
                                                        "USER"
                                                )
                                ))
                )
                .andExpect(status().isOk())
                .andExpect(
                        jsonPath("$.data.content[0].id")
                                .value(12)
                )
                .andExpect(
                        jsonPath("$.data.content[0].title")
                                .value("작성 중인 리뷰")
                )
                .andExpect(
                        jsonPath(
                                "$.data.content[0].bookTitle"
                        ).value("데미안")
                )
                .andExpect(
                        jsonPath("$.data.page")
                                .value(0)
                )
                .andExpect(
                        jsonPath("$.data.size")
                                .value(20)
                )
                .andExpect(
                        jsonPath("$.data.totalElements")
                                .value(21)
                )
                .andExpect(
                        jsonPath("$.data.totalPages")
                                .value(2)
                )
                .andExpect(
                        jsonPath("$.data.first")
                                .value(true)
                )
                .andExpect(
                        jsonPath("$.data.last")
                                .value(false)
                );

        verify(queryService).getMyDrafts(
                42L,
                0,
                20
        );
    }

    @Test
    void passesPageOptions() throws Exception {
        when(queryService.getMyDrafts(
                42L,
                2,
                10
        )).thenReturn(
                new DraftListResponse(
                        List.of(),
                        2,
                        10,
                        25,
                        3,
                        false,
                        true
                )
        );

        mockMvc.perform(
                        get("/api/v1/reviews/drafts")
                                .param("page", "2")
                                .param("size", "10")
                                .with(jwt().jwt(token ->
                                        token.subject("42")
                                                .claim(
                                                        "role",
                                                        "USER"
                                                )
                                ))
                )
                .andExpect(status().isOk())
                .andExpect(
                        jsonPath("$.data.content")
                                .isEmpty()
                )
                .andExpect(
                        jsonPath("$.data.page")
                                .value(2)
                )
                .andExpect(
                        jsonPath("$.data.size")
                                .value(10)
                );

        verify(queryService).getMyDrafts(
                42L,
                2,
                10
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
                .andExpect(status().isUnauthorized());
    }

    @Test
    void rejectsUnauthenticatedDraftList()
            throws Exception {
        mockMvc.perform(
                        get("/api/v1/reviews/drafts")
                )
                .andExpect(status().isUnauthorized());
    }

    @Test
    void requiresStatus() throws Exception {
        mockMvc.perform(
                        post("/api/v1/reviews")
                                .with(jwt().jwt(token ->
                                        token.subject("42")
                                                .claim(
                                                        "role",
                                                        "USER"
                                                )
                                ))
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

    @Test
    void requiresLoginForUpdate()
            throws Exception {
        mockMvc.perform(
                        put(
                                "/api/v1/reviews/{reviewId}",
                                621L
                        )
                                .with(csrf())
                                .contentType(
                                        MediaType.APPLICATION_JSON
                                )
                                .content(publishRequest())
                )
                .andExpect(status().isUnauthorized());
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