package com.shiori.review.controller;

import com.shiori.global.security.config.SecurityConfig;
import com.shiori.global.security.handler.RestAccessDeniedHandler;
import com.shiori.global.security.handler.RestAuthenticationEntryPoint;
import com.shiori.global.security.jwt.JwtRoleConverter;
import com.shiori.review.dto.response.UserReviewListResponse;
import com.shiori.review.dto.response.UserReviewSummaryResponse;
import com.shiori.review.service.UserReviewQueryService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(UserReviewController.class)
@Import({
        SecurityConfig.class,
        RestAuthenticationEntryPoint.class,
        RestAccessDeniedHandler.class,
        JwtRoleConverter.class
})
class UserReviewControllerTest {

    private static final Long USER_ID = 10L;
    private static final Long VIEWER_ID = 20L;

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private UserReviewQueryService queryService;

    @MockitoBean
    private JwtDecoder jwtDecoder;

    @Test
    void returnsGuestReviews() throws Exception {
        when(queryService.getReviews(
                USER_ID,
                null,
                0,
                4
        )).thenReturn(response(false, false));

        mockMvc.perform(
                        get(
                                "/api/v1/users/{userId}/reviews",
                                USER_ID
                        )
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success")
                        .value(true))
                .andExpect(jsonPath("$.data.content.length()")
                        .value(1))
                .andExpect(jsonPath("$.data.content[0].id")
                        .value(30))
                .andExpect(jsonPath("$.data.content[0].title")
                        .value("리뷰 제목"))
                .andExpect(jsonPath("$.data.content[0].book.id")
                        .value(40))
                .andExpect(jsonPath("$.data.content[0].author.id")
                        .value(USER_ID))
                .andExpect(jsonPath("$.data.content[0].isLiked")
                        .value(false))
                .andExpect(jsonPath(
                        "$.data.content[0].isBookmarked"
                ).value(false))
                .andExpect(jsonPath("$.data.page")
                        .value(0))
                .andExpect(jsonPath("$.data.size")
                        .value(4));

        verify(queryService).getReviews(
                USER_ID,
                null,
                0,
                4
        );
    }

    @Test
    void returnsViewerReviews() throws Exception {
        when(queryService.getReviews(
                USER_ID,
                VIEWER_ID,
                1,
                4
        )).thenReturn(response(true, true));

        mockMvc.perform(
                        get(
                                "/api/v1/users/{userId}/reviews",
                                USER_ID
                        )
                                .param("page", "1")
                                .param("size", "4")
                                .with(jwt().jwt(token ->
                                        token.subject(
                                                VIEWER_ID.toString()
                                        )
                                ))
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content[0].isLiked")
                        .value(true))
                .andExpect(jsonPath(
                        "$.data.content[0].isBookmarked"
                ).value(true));

        verify(queryService).getReviews(
                USER_ID,
                VIEWER_ID,
                1,
                4
        );
    }

    private UserReviewListResponse response(
            boolean liked,
            boolean bookmarked
    ) {
        UserReviewSummaryResponse review =
                new UserReviewSummaryResponse(
                        30L,
                        "리뷰 제목",
                        "review.jpg",
                        "리뷰 본문 요약",
                        (short) 8,
                        new UserReviewSummaryResponse.BookInfo(
                                40L,
                                "데미안",
                                "헤르만 헤세"
                        ),
                        new UserReviewSummaryResponse.AuthorInfo(
                                USER_ID,
                                "작성자",
                                "profile.jpg"
                        ),
                        List.of(
                                new UserReviewSummaryResponse.EmotionInfo(
                                        2L,
                                        "감동적임"
                                )
                        ),
                        List.of(
                                new UserReviewSummaryResponse.HashtagInfo(
                                        3L,
                                        "인생책"
                                )
                        ),
                        5,
                        2,
                        1,
                        liked,
                        bookmarked,
                        OffsetDateTime.of(
                                2026,
                                9,
                                29,
                                12,
                                0,
                                0,
                                0,
                                ZoneOffset.UTC
                        )
                );

        return new UserReviewListResponse(
                List.of(review),
                0,
                4,
                1,
                1,
                true,
                true
        );
    }
}