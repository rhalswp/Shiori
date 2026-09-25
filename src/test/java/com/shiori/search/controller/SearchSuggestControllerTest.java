package com.shiori.search.controller;

import com.shiori.search.dto.response.BookSuggestionResponse;
import com.shiori.search.dto.response.ReviewSuggestionResponse;
import com.shiori.search.dto.response.SearchSuggestResponse;
import com.shiori.search.dto.response.UserSuggestionResponse;
import com.shiori.search.repository.SearchRequestRateLimitRepository;
import com.shiori.search.service.SearchSuggestService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(SearchSuggestController.class)
@AutoConfigureMockMvc(addFilters = false)
class SearchSuggestControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private SearchRequestRateLimitRepository rateLimitRepository;

    @MockitoBean
    private SearchSuggestService searchSuggestService;

    @BeforeEach
    void allowSearchRequests() {
        when(rateLimitRepository.isAllowed(anyString()))
                .thenReturn(true);
    }

    @Test
    void returnsBookReviewAndUserSuggestionsForKeyword()
            throws Exception {
        SearchSuggestResponse response =
                new SearchSuggestResponse(
                        List.of(
                                new BookSuggestionResponse(
                                        1L,
                                        "데미안",
                                        "헤르만 헤세",
                                        "민음사",
                                        "book-image",
                                        List.of("성장")
                                )
                        ),
                        List.of(
                                new ReviewSuggestionResponse(
                                        10L,
                                        "데미안을 읽고",
                                        1L,
                                        "데미안",
                                        "헤르만 헤세",
                                        "민음사",
                                        "book-image",
                                        "독서하는사람",
                                        "리뷰 내용",
                                        "review-image",
                                        List.of("고전")
                                )
                        ),
                        List.of(
                                new UserSuggestionResponse(
                                        20L,
                                        "데미안좋아",
                                        "profile-image"
                                )
                        )
                );

        when(searchSuggestService.suggest("데미안"))
                .thenReturn(response);

        mockMvc.perform(
                        get("/api/v1/search/suggest")
                                .param("keyword", "데미안")
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.books[0].id").value(1))
                .andExpect(jsonPath("$.data.books[0].title")
                        .value("데미안"))
                .andExpect(jsonPath("$.data.reviews[0].id").value(10))
                .andExpect(jsonPath("$.data.reviews[0].bookTitle")
                        .value("데미안"))
                .andExpect(jsonPath("$.data.reviews[0].authorNickname")
                        .value("독서하는사람"))
                .andExpect(jsonPath("$.data.users[0].id").value(20))
                .andExpect(jsonPath("$.data.users[0].nickname")
                        .value("데미안좋아"))
                .andExpect(jsonPath("$.data.hashtags").doesNotExist());

        verify(searchSuggestService).suggest("데미안");
    }

    @Test
    void returnsEmptySuggestionsForOnlyHash()
            throws Exception {
        when(searchSuggestService.suggest("#"))
                .thenReturn(new SearchSuggestResponse(
                        List.of(),
                        List.of(),
                        List.of()
                ));

        mockMvc.perform(
                        get("/api/v1/search/suggest")
                                .param("keyword", "#")
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.books").isEmpty())
                .andExpect(jsonPath("$.data.reviews").isEmpty())
                .andExpect(jsonPath("$.data.users").isEmpty());

        verify(searchSuggestService).suggest("#");
    }

    @Test
    void rejectsSearchWhenRateLimitExceeded()
            throws Exception {
        when(rateLimitRepository.isAllowed(anyString()))
                .thenReturn(false);

        mockMvc.perform(
                        get("/api/v1/search/suggest")
                                .param("keyword", "데미안")
                )
                .andExpect(status().isTooManyRequests())
                .andExpect(jsonPath("$.error.code")
                        .value("TOO_MANY_REQUESTS"));

        verifyNoInteractions(searchSuggestService);
    }
}