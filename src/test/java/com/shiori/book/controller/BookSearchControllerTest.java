package com.shiori.book.controller;

import com.shiori.book.dto.response.ExternalBookResponse;
import com.shiori.book.dto.response.ExternalBookSearchResponse;
import com.shiori.book.service.BookSearchService;
import com.shiori.global.exception.BusinessException;
import com.shiori.global.exception.ErrorCode;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.Map;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(BookSearchController.class)
class BookSearchControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private BookSearchService bookSearchService;

    @MockitoBean
    private JwtDecoder jwtDecoder;

    @Test
    void returnsExternalBookSearch() throws Exception {
        when(bookSearchService.searchExternal("데미안"))
                .thenReturn(
                        new ExternalBookSearchResponse(
                                List.of(
                                        new ExternalBookResponse(
                                                "9788954699914",
                                                "데미안",
                                                "헤르만 헤세",
                                                "민음사",
                                                "https://image.example/demian.jpg",
                                                101L
                                        )
                                )
                        )
                );

        mockMvc.perform(
                        get(
                                "/api/v1/books/search/external"
                        )
                                .param(
                                        "keyword",
                                        "데미안"
                                )
                                .with(
                                        jwt().jwt(token ->
                                                token.subject("42")
                                        )
                                )
                )
                .andExpect(
                        status().isOk()
                )
                .andExpect(
                        jsonPath("$.success")
                                .value(true)
                )
                .andExpect(
                        jsonPath("$.data.items[0].isbn")
                                .value("9788954699914")
                )
                .andExpect(
                        jsonPath("$.data.items[0].title")
                                .value("데미안")
                )
                .andExpect(
                        jsonPath("$.data.items[0].author")
                                .value("헤르만 헤세")
                )
                .andExpect(
                        jsonPath("$.data.items[0].publisher")
                                .value("민음사")
                )
                .andExpect(
                        jsonPath(
                                "$.data.items[0].thumbnailUrl"
                        ).value(
                                "https://image.example/demian.jpg"
                        )
                )
                .andExpect(
                        jsonPath("$.data.items[0].bookId")
                                .value(101)
                )
                .andExpect(
                        jsonPath("$.error")
                                .doesNotExist()
                );

        verify(bookSearchService)
                .searchExternal("데미안");
    }

    @Test
    void requiresAuthentication() throws Exception {
        mockMvc.perform(
                        get(
                                "/api/v1/books/search/external"
                        )
                                .param(
                                        "keyword",
                                        "데미안"
                                )
                )
                .andExpect(
                        status().isUnauthorized()
                );
    }

    @Test
    void requiresKeyword() throws Exception {
        when(bookSearchService.searchExternal(null))
                .thenThrow(
                        new BusinessException(
                                ErrorCode.INVALID_INPUT,
                                Map.of(
                                        "keyword",
                                        "검색어를 입력해 주세요."
                                )
                        )
                );

        mockMvc.perform(
                        get(
                                "/api/v1/books/search/external"
                        )
                                .with(
                                        jwt().jwt(token ->
                                                token.subject("42")
                                        )
                                )
                )
                .andExpect(
                        status().isBadRequest()
                )
                .andExpect(
                        jsonPath("$.error.code")
                                .value("INVALID_INPUT")
                )
                .andExpect(
                        jsonPath(
                                "$.error.fields.keyword"
                        ).value(
                                "검색어를 입력해 주세요."
                        )
                );

        verify(bookSearchService)
                .searchExternal(null);
    }
}