package com.shiori.review.controller;

import com.shiori.review.dto.request.ReviewWriteRequest;
import com.shiori.review.dto.response.DraftListResponse;
import com.shiori.review.dto.response.DraftSummaryResponse;
import com.shiori.review.service.DraftService;
import com.shiori.review.service.ReviewDraftQueryService;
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
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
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
                                .content(validDraftRequest())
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
                )
                .andExpect(
                        jsonPath("$.error")
                                .doesNotExist()
                );

        verify(draftService).create(
                eq(42L),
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
                        jsonPath("$.success")
                                .value(true)
                )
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
                )
                .andExpect(
                        jsonPath("$.data.totalElements")
                                .value(25)
                )
                .andExpect(
                        jsonPath("$.data.totalPages")
                                .value(3)
                )
                .andExpect(
                        jsonPath("$.data.first")
                                .value(false)
                )
                .andExpect(
                        jsonPath("$.data.last")
                                .value(true)
                );

        verify(queryService).getMyDrafts(
                42L,
                2,
                10
        );
    }

    @Test
    void rejectsUnauthenticatedRequest() throws Exception {
        mockMvc.perform(
                        get("/api/v1/reviews/drafts")
                )
                .andExpect(status().isUnauthorized());
    }

    @Test
    void rejectsRequestWithoutStatus() throws Exception {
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
                                          "title": "작성 중인 제목",
                                          "content": "작성 중인 본문"
                                        }
                                        """)
                )
                .andExpect(status().isBadRequest())
                .andExpect(
                        jsonPath("$.error.code")
                                .value("INVALID_INPUT")
                )
                .andExpect(
                        jsonPath("$.error.fields.status")
                                .exists()
                );
    }

    private String validDraftRequest() {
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
}