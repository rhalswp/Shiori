package com.shiori.review.controller;

import com.shiori.global.security.config.SecurityConfig;
import com.shiori.global.security.handler.RestAccessDeniedHandler;
import com.shiori.global.security.handler.RestAuthenticationEntryPoint;
import com.shiori.global.security.jwt.JwtRoleConverter;
import com.shiori.review.dto.request.ReviewExploreRequest;
import com.shiori.review.dto.response.ReviewExploreResponse;
import com.shiori.review.service.ReviewExploreService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import com.shiori.global.exception.BusinessException;
import com.shiori.global.exception.ErrorCode;

import static org.mockito.Mockito.verifyNoInteractions;

import java.util.List;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ReviewExploreController.class)
@Import({
        SecurityConfig.class,
        RestAuthenticationEntryPoint.class,
        RestAccessDeniedHandler.class,
        JwtRoleConverter.class
})
class ReviewExploreControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ReviewExploreService exploreService;

    @MockitoBean
    private JwtDecoder jwtDecoder;

    @Test
    void allowsGuestAccessWithoutParameters() throws Exception {
        ReviewExploreRequest request = new ReviewExploreRequest(
                null, null, null, null, null, null, null
        );

        when(exploreService.getReviews(request, null))
                .thenReturn(new ReviewExploreResponse(
                        List.of(),
                        null,
                        false
                ));

        mockMvc.perform(get("/api/v1/reviews"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.content").isArray())
                .andExpect(jsonPath("$.data.content").isEmpty())
                .andExpect(jsonPath("$.data.hasNext").value(false));

        verify(exploreService).getReviews(request, null);
    }

    @Test
    void bindsFiltersAndPaginationParameters() throws Exception {
        ReviewExploreRequest request = new ReviewExploreRequest(
                10L,
                List.of(1L, 2L),
                List.of(3L, 4L),
                "인생책",
                "opaque-cursor",
                10,
                "POPULAR"
        );

        when(exploreService.getReviews(request, null))
                .thenReturn(new ReviewExploreResponse(
                        List.of(),
                        null,
                        false
                ));

        mockMvc.perform(
                        get("/api/v1/reviews")
                                .param("bookId", "10")
                                .param("genreIds", "1", "2")
                                .param("emotionIds", "3", "4")
                                .param("hashtag", "인생책")
                                .param("cursor", "opaque-cursor")
                                .param("size", "10")
                                .param("sort", "POPULAR")
                )
                .andExpect(status().isOk());

        verify(exploreService).getReviews(request, null);
    }

    @Test
    void passesAuthenticatedViewerId() throws Exception {
        ReviewExploreRequest request = new ReviewExploreRequest(
                null, null, null, null, null, null, null
        );

        when(exploreService.getReviews(request, 100L))
                .thenReturn(new ReviewExploreResponse(
                        List.of(),
                        null,
                        false
                ));

        mockMvc.perform(
                        get("/api/v1/reviews")
                                .with(jwt().jwt(token ->
                                        token.subject("100")
                                ))
                )
                .andExpect(status().isOk());

        verify(exploreService).getReviews(request, 100L);
    }

    @Test
    void rejectsNonPositiveBookIdBeforeCallingService() throws Exception {
        mockMvc.perform(
                        get("/api/v1/reviews")
                                .param("bookId", "0")
                )
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.error.code").value("INVALID_INPUT"));

        verifyNoInteractions(exploreService);
    }

    @Test
    void rejectsNonPositiveSizeBeforeCallingService() throws Exception {
        mockMvc.perform(
                        get("/api/v1/reviews")
                                .param("size", "0")
                )
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.error.code").value("INVALID_INPUT"));

        verifyNoInteractions(exploreService);
    }

    @Test
    void returnsInvalidInputWhenServiceRejectsCursor() throws Exception {
        ReviewExploreRequest request = new ReviewExploreRequest(
                null,
                null,
                null,
                null,
                "invalid!",
                null,
                null
        );

        when(exploreService.getReviews(request, null))
                .thenThrow(new BusinessException(ErrorCode.INVALID_INPUT));

        mockMvc.perform(
                        get("/api/v1/reviews")
                                .param("cursor", "invalid!")
                )
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.error.code").value("INVALID_INPUT"));

        verify(exploreService).getReviews(request, null);
    }
}