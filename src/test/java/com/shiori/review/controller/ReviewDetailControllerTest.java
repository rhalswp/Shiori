package com.shiori.review.controller;

import com.shiori.global.security.config.SecurityConfig;
import com.shiori.global.security.handler.RestAccessDeniedHandler;
import com.shiori.global.security.handler.RestAuthenticationEntryPoint;
import com.shiori.global.security.jwt.JwtRoleConverter;
import com.shiori.review.dto.response.ReviewDetail;
import com.shiori.review.entity.ReviewStatus;
import com.shiori.review.service.ReviewDetailService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.OffsetDateTime;
import java.util.List;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ReviewDetailController.class)
@Import({
        SecurityConfig.class,
        RestAuthenticationEntryPoint.class,
        RestAccessDeniedHandler.class,
        JwtRoleConverter.class
})
class ReviewDetailControllerTest {

    private static final Long REVIEW_ID = 10L;
    private static final Long VIEWER_ID = 2L;

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ReviewDetailService reviewDetailService;

    @MockitoBean
    private JwtDecoder jwtDecoder;

    @Test
    void returnsPublishedReviewForGuest() throws Exception {
        when(reviewDetailService.getDetail(
                REVIEW_ID,
                null
        )).thenReturn(
                detail(
                        false,
                        false,
                        false
                )
        );

        mockMvc.perform(
                        get(
                                "/api/v1/reviews/{reviewId}",
                                REVIEW_ID
                        )
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success")
                        .value(true))
                .andExpect(jsonPath("$.data.id")
                        .value(REVIEW_ID))
                .andExpect(jsonPath("$.data.title")
                        .value("리뷰 제목"))
                .andExpect(jsonPath("$.data.images.length()")
                        .value(1))
                .andExpect(jsonPath("$.data.images[0].id")
                        .value(11))
                .andExpect(jsonPath("$.data.images[0].isThumbnail")
                        .value(true))
                .andExpect(jsonPath("$.data.isLiked")
                        .value(false))
                .andExpect(jsonPath("$.data.isBookmarked")
                        .value(false))
                .andExpect(jsonPath("$.data.isMine")
                        .value(false));

        verify(reviewDetailService).getDetail(
                REVIEW_ID,
                null
        );
    }

    @Test
    void returnsViewerReactions() throws Exception {
        when(reviewDetailService.getDetail(
                REVIEW_ID,
                VIEWER_ID
        )).thenReturn(
                detail(
                        true,
                        true,
                        false
                )
        );

        mockMvc.perform(
                        get(
                                "/api/v1/reviews/{reviewId}",
                                REVIEW_ID
                        )
                                .with(jwt().jwt(token ->
                                        token.subject(
                                                VIEWER_ID.toString()
                                        )
                                ))
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.isLiked")
                        .value(true))
                .andExpect(jsonPath("$.data.isBookmarked")
                        .value(true))
                .andExpect(jsonPath("$.data.isMine")
                        .value(false));

        verify(reviewDetailService).getDetail(
                REVIEW_ID,
                VIEWER_ID
        );
    }

    @Test
    void keepsDraftListProtected() throws Exception {
        mockMvc.perform(
                        get("/api/v1/reviews/drafts")
                )
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.success")
                        .value(false))
                .andExpect(jsonPath("$.error.code")
                        .value("UNAUTHORIZED"));
    }

    private ReviewDetail detail(
            boolean liked,
            boolean bookmarked,
            boolean mine
    ) {
        OffsetDateTime publishedAt =
                OffsetDateTime.now();

        return new ReviewDetail(
                REVIEW_ID,
                "리뷰 제목",
                "리뷰 본문",
                (short) 8,
                ReviewStatus.PUBLISHED,
                new ReviewDetail.BookInfo(
                        20L,
                        "도서 제목",
                        "도서 저자",
                        "book.jpg"
                ),
                new ReviewDetail.AuthorInfo(
                        1L,
                        "reviewer",
                        "profile.jpg"
                ),
                List.of(
                        new ReviewDetail.ImageInfo(
                                11L,
                                "review.jpg",
                                true,
                                0
                        )
                ),
                List.of(),
                List.of(),
                3,
                2,
                1,
                liked,
                bookmarked,
                mine,
                publishedAt,
                publishedAt
        );
    }
}