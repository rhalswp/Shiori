package com.shiori.search.controller;

import com.shiori.search.dto.response.BookSearchItemResponse;
import com.shiori.search.dto.response.BookSearchResponse;
import com.shiori.search.service.BookSearchService;
import com.shiori.search.repository.SearchRequestRateLimitRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.util.List;

import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.mockito.ArgumentMatchers.anyString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(BookSearchController.class)
@AutoConfigureMockMvc(addFilters = false)
class BookSearchControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private BookSearchService bookSearchService;

    @MockitoBean
    private SearchRequestRateLimitRepository rateLimitRepository;

    @BeforeEach
    void setUpRateLimit() {
        when(rateLimitRepository.isPageAllowed(anyString()))
                .thenReturn(true);
    }

    @Test
    void returnsBookSearchResultWithSearchFilters()
            throws Exception {

        BookSearchItemResponse item =
                new BookSearchItemResponse(
                        21L,
                        "9780000000001",
                        "데미안",
                        "헤르만 헤세",
                        "민음사",
                        "book-image",
                        BigDecimal.ZERO.setScale(1),
                        0,
                        0,
                        0,
                        0
                );

        BookSearchResponse response =
                new BookSearchResponse(
                        List.of(item),
                        0,
                        12,
                        1L,
                        1,
                        true,
                        true
                );

        when(bookSearchService.search(
                eq("데미안"),
                eq(List.of(9L)),
                eq(List.of(2L)),
                eq("POPULAR"),
                eq(0),
                eq(12)
        )).thenReturn(response);

        mockMvc.perform(
                        get("/api/v1/books")
                                .param("keyword", "데미안")
                                .param("genreIds", "9")
                                .param("emotionIds", "2")
                                .param("sort", "POPULAR")
                                .param("page", "0")
                                .param("size", "12")
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.content[0].id")
                        .value(21))
                .andExpect(jsonPath("$.data.content[0].title")
                        .value("데미안"))
                .andExpect(jsonPath("$.data.content[0].author")
                        .value("헤르만 헤세"))
                .andExpect(jsonPath("$.data.content[0].publisher")
                        .value("민음사"))
                .andExpect(jsonPath("$.data.page").value(0))
                .andExpect(jsonPath("$.data.size").value(12))
                .andExpect(jsonPath("$.data.totalElements")
                        .value(1))
                .andExpect(jsonPath("$.data.totalPages")
                        .value(1));

        verify(bookSearchService).search(
                eq("데미안"),
                eq(List.of(9L)),
                eq(List.of(2L)),
                eq("POPULAR"),
                eq(0),
                eq(12)
        );
    }

    @Test
    void usesDefaultSearchParametersWhenParametersAreOmitted()
            throws Exception {

        BookSearchResponse response =
                new BookSearchResponse(
                        List.of(),
                        0,
                        12,
                        0L,
                        0,
                        true,
                        true
                );

        when(bookSearchService.search(
                eq(null),
                eq(null),
                eq(null),
                eq(null),
                eq(0),
                eq(12)
        )).thenReturn(response);

        mockMvc.perform(
                        get("/api/v1/books")
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.content").isEmpty())
                .andExpect(jsonPath("$.data.page").value(0))
                .andExpect(jsonPath("$.data.size").value(12))
                .andExpect(jsonPath("$.data.totalElements")
                        .value(0))
                .andExpect(jsonPath("$.data.totalPages")
                        .value(0));

        verify(bookSearchService).search(
                eq(null),
                eq(null),
                eq(null),
                eq(null),
                eq(0),
                eq(12)
        );
    }
}