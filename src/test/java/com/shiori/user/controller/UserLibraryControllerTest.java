package com.shiori.user.controller;

import com.shiori.user.dto.request.LibraryType;
import com.shiori.user.dto.response.LibraryItemResponse;
import com.shiori.user.dto.response.LibraryListResponse;
import com.shiori.user.service.LibraryQueryService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.data.domain.PageRequest;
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

@WebMvcTest(UserLibraryController.class)
class UserLibraryControllerTest {

    private static final Long USER_ID = 1L;

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private LibraryQueryService libraryQueryService;

    @MockitoBean
    private JwtDecoder jwtDecoder;

    @Test
    void returnsLibrary() throws Exception {
        PageRequest pageable = PageRequest.of(0, 12);

        when(libraryQueryService.getLibrary(
                USER_ID,
                LibraryType.BOOKMARK,
                pageable
        )).thenReturn(response());

        mockMvc.perform(
                        get("/api/v1/users/me/library")
                                .param("type", "BOOKMARK")
                                .with(jwt().jwt(token ->
                                        token.subject(
                                                USER_ID.toString()
                                        )
                                ))
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.content.length()")
                        .value(1))
                .andExpect(jsonPath(
                        "$.data.content[0].book.id"
                ).value(20))
                .andExpect(jsonPath(
                        "$.data.content[0].book.title"
                ).value("데미안"))
                .andExpect(jsonPath(
                        "$.data.content[0].review.id"
                ).value(10))
                .andExpect(jsonPath(
                        "$.data.content[0].review.title"
                ).value("저장한 리뷰"))
                .andExpect(jsonPath("$.data.page").value(0))
                .andExpect(jsonPath("$.data.size").value(12))
                .andExpect(jsonPath("$.data.totalElements")
                        .value(1));

        verify(libraryQueryService).getLibrary(
                USER_ID,
                LibraryType.BOOKMARK,
                pageable
        );
    }

    @Test
    void requiresLogin() throws Exception {
        mockMvc.perform(
                        get("/api/v1/users/me/library")
                                .param("type", "WISH")
                )
                .andExpect(status().isUnauthorized());
    }

    @Test
    void rejectsInvalidType() throws Exception {
        mockMvc.perform(
                        get("/api/v1/users/me/library")
                                .param("type", "UNKNOWN")
                                .with(jwt())
                )
                .andExpect(status().isBadRequest());
    }

    @Test
    void rejectsInvalidSize() throws Exception {
        mockMvc.perform(
                        get("/api/v1/users/me/library")
                                .param("type", "READ")
                                .param("size", "0")
                                .with(jwt())
                )
                .andExpect(status().isBadRequest());
    }

    private LibraryListResponse response() {
        OffsetDateTime savedAt =
                OffsetDateTime.of(
                        2026,
                        10,
                        2,
                        9,
                        0,
                        0,
                        0,
                        ZoneOffset.UTC
                );

        LibraryItemResponse item =
                new LibraryItemResponse(
                        new LibraryItemResponse.BookInfo(
                                20L,
                                "데미안",
                                "헤르만 헤세",
                                "book.webp"
                        ),
                        new LibraryItemResponse.ReviewInfo(
                                10L,
                                "저장한 리뷰",
                                "review.webp"
                        ),
                        savedAt
                );

        return new LibraryListResponse(
                List.of(item),
                0,
                12,
                1L,
                1,
                true,
                true
        );
    }
}