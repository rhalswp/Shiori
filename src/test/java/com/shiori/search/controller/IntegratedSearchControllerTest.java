package com.shiori.search.controller;

import com.shiori.search.dto.request.IntegratedSearchType;
import com.shiori.search.dto.response.IntegratedSearchCountResponse;
import com.shiori.search.dto.response.IntegratedSearchResponse;
import com.shiori.search.service.IntegratedSearchService;
import com.shiori.search.repository.SearchRequestRateLimitRepository;
import com.shiori.search.dto.response.HashtagSearchItemResponse;
import com.shiori.search.dto.response.IntegratedSearchPageResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.Map;

import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.mockito.ArgumentMatchers.anyString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(IntegratedSearchController.class)
@AutoConfigureMockMvc(addFilters = false)
class IntegratedSearchControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private IntegratedSearchService integratedSearchService;

    @MockitoBean
    private SearchRequestRateLimitRepository rateLimitRepository;

    @BeforeEach
    void setUpRateLimit() {
        when(rateLimitRepository.isPageAllowed(anyString()))
                .thenReturn(true);
    }

    @Test
    void returnsAllSearchCounts()
            throws Exception {

        IntegratedSearchResponse response =
                new IntegratedSearchResponse(
                        "데미안",
                        new IntegratedSearchCountResponse(
                                2L,
                                2L,
                                1L,
                                3L
                        ),
                        List.of(),
                        Map.of("content", List.of())
                );

        when(integratedSearchService.search(
                eq("데미안"),
                eq(IntegratedSearchType.BOOK),
                isNull(),
                isNull(),
                isNull(),
                eq(0),
                eq(12)
        )).thenReturn(response);

        mockMvc.perform(
                        get("/api/v1/search")
                                .param("keyword", "데미안")
                                .param("type", "BOOK")
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.keyword")
                        .value("데미안"))
                .andExpect(jsonPath("$.data.counts.book")
                        .value(2))
                .andExpect(jsonPath("$.data.counts.review")
                        .value(2))
                .andExpect(jsonPath("$.data.counts.user")
                        .value(1))
                .andExpect(jsonPath("$.data.counts.hashtag")
                        .value(3));

        verify(integratedSearchService).search(
                eq("데미안"),
                eq(IntegratedSearchType.BOOK),
                isNull(),
                isNull(),
                isNull(),
                eq(0),
                eq(12)
        );
    }

    @Test
    void returnsHashtagSearchResults() throws Exception {
        IntegratedSearchResponse response =
                new IntegratedSearchResponse(
                        "고전",
                        new IntegratedSearchCountResponse(
                                0L,
                                0L,
                                0L,
                                1L
                        ),
                        List.of(),
                        new IntegratedSearchPageResponse(
                                List.of(
                                        new HashtagSearchItemResponse(
                                                9L,
                                                "고전",
                                                12
                                        )
                                ),
                                0,
                                12,
                                1L,
                                1,
                                true,
                                true
                        )
                );

        when(integratedSearchService.search(
                eq("고전"),
                eq(IntegratedSearchType.HASHTAG),
                isNull(),
                isNull(),
                isNull(),
                eq(0),
                eq(12)
        )).thenReturn(response);

        mockMvc.perform(
                        get("/api/v1/search")
                                .param("keyword", "고전")
                                .param("type", "HASHTAG")
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.keyword")
                        .value("고전"))
                .andExpect(jsonPath("$.data.counts.hashtag")
                        .value(1))
                .andExpect(jsonPath(
                        "$.data.result.content[0].id"
                ).value(9))
                .andExpect(jsonPath(
                        "$.data.result.content[0].name"
                ).value("고전"))
                .andExpect(jsonPath(
                        "$.data.result.content[0].usageCount"
                ).value(12));

        verify(integratedSearchService).search(
                eq("고전"),
                eq(IntegratedSearchType.HASHTAG),
                isNull(),
                isNull(),
                isNull(),
                eq(0),
                eq(12)
        );
    }
}