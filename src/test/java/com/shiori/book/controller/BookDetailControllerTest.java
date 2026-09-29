package com.shiori.book.controller;

import com.shiori.book.dto.response.BookDetailResponse;
import com.shiori.book.service.BookDetailService;
import com.shiori.book.service.BookViewIdentityService;
import com.shiori.book.service.BookViewService;
import com.shiori.global.security.config.SecurityConfig;
import com.shiori.global.security.handler.RestAccessDeniedHandler;
import com.shiori.global.security.handler.RestAuthenticationEntryPoint;
import com.shiori.global.security.jwt.JwtRoleConverter;
import com.shiori.book.repository.BookViewRateLimitRepository;
import jakarta.servlet.http.HttpServletRequest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.hamcrest.Matchers.containsString;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(BookDetailController.class)
@Import(SecurityConfig.class)
class BookDetailControllerTest {

    private static final Long BOOK_ID = 10L;

    private static final String VISITOR_ID =
            "7a4f80aa-182d-4b89-b773-36b38845c075";

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private BookDetailService bookDetailService;

    @MockitoBean
    private BookViewService bookViewService;

    @MockitoBean
    private BookViewIdentityService identityService;

    @MockitoBean
    private BookViewRateLimitRepository rateLimitRepository;

    @MockitoBean
    private JwtDecoder jwtDecoder;

    @MockitoBean
    private JwtRoleConverter jwtRoleConverter;

    @MockitoBean
    private RestAuthenticationEntryPoint authenticationEntryPoint;

    @MockitoBean
    private RestAccessDeniedHandler accessDeniedHandler;

    @Test
    void returnsBookDetailForGuest() throws Exception {
        ResponseCookie cookie =
                ResponseCookie.from(
                                BookViewIdentityService.COOKIE_NAME,
                                VISITOR_ID
                        )
                        .httpOnly(true)
                        .sameSite("Lax")
                        .path("/")
                        .build();

        when(identityService.resolve(
                isNull(),
                any(HttpServletRequest.class)
        )).thenReturn(
                new BookViewIdentityService.Identity(
                        "visitor:" + VISITOR_ID,
                        cookie
                )
        );

        when(rateLimitRepository.isAllowed(anyString()))
                .thenReturn(true);

        when(bookDetailService.getDetail(
                BOOK_ID,
                null
        )).thenReturn(response(false, false));

        mockMvc.perform(
                        get("/api/v1/books/{bookId}", BOOK_ID)
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.id").value(BOOK_ID))
                .andExpect(jsonPath("$.data.title").value("데미안"))
                .andExpect(jsonPath("$.data.genre.id").value(8))
                .andExpect(jsonPath("$.data.genre.name").value("문학"))
                .andExpect(jsonPath("$.data.averageRating").value(8.5))
                .andExpect(jsonPath("$.data.viewCount").value(32))
                .andExpect(jsonPath("$.data.isWished").value(false))
                .andExpect(jsonPath("$.data.isRead").value(false))
                .andExpect(
                        jsonPath("$.data.topEmotions[0].name")
                                .value("감동적임")
                )
                .andExpect(
                        jsonPath("$.data.popularHashtags[0].name")
                                .value("인생책")
                )
                .andExpect(
                        header().string(
                                HttpHeaders.SET_COOKIE,
                                containsString(
                                        "bookViewVisitor="
                                                + VISITOR_ID
                                )
                        )
                )
                .andExpect(jsonPath("$.error").isEmpty());

        verify(bookViewService).record(
                BOOK_ID,
                "visitor:" + VISITOR_ID
        );

        verify(bookDetailService).getDetail(
                BOOK_ID,
                null
        );
    }

    @Test
    void returnsBookDetailForLoggedInUser() throws Exception {
        when(identityService.resolve(
                eq(20L),
                any(HttpServletRequest.class)
        )).thenReturn(
                new BookViewIdentityService.Identity(
                        "user:20",
                        null
                )
        );

        when(bookDetailService.getDetail(
                BOOK_ID,
                20L
        )).thenReturn(response(true, true));

        mockMvc.perform(
                        get("/api/v1/books/{bookId}", BOOK_ID)
                                .with(jwt().jwt(token ->
                                        token.subject("20")
                                ))
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.id").value(BOOK_ID))
                .andExpect(jsonPath("$.data.isWished").value(true))
                .andExpect(jsonPath("$.data.isRead").value(true))
                .andExpect(
                        header().doesNotExist(
                                HttpHeaders.SET_COOKIE
                        )
                );

        verify(bookViewService).record(
                BOOK_ID,
                "user:20"
        );

        verify(bookDetailService).getDetail(
                BOOK_ID,
                20L
        );
    }

    @Test
    void allowsBookDetailWithoutAuthentication()
            throws Exception {
        when(identityService.resolve(
                isNull(),
                any(HttpServletRequest.class)
        )).thenReturn(
                new BookViewIdentityService.Identity(
                        "visitor:" + VISITOR_ID,
                        null
                )
        );

        when(bookDetailService.getDetail(
                BOOK_ID,
                null
        )).thenReturn(response(false, false));

        mockMvc.perform(
                        get("/api/v1/books/{bookId}", BOOK_ID)
                )
                .andExpect(status().isOk());
    }

    @Test
    void rejectsNewGuestWhenRateLimitExceeded()
            throws Exception {
        ResponseCookie cookie =
                ResponseCookie.from(
                                BookViewIdentityService.COOKIE_NAME,
                                VISITOR_ID
                        )
                        .httpOnly(true)
                        .sameSite("Lax")
                        .path("/")
                        .build();

        when(identityService.resolve(
                isNull(),
                any(HttpServletRequest.class)
        )).thenReturn(
                new BookViewIdentityService.Identity(
                        "visitor:" + VISITOR_ID,
                        cookie
                )
        );

        when(rateLimitRepository.isAllowed(anyString()))
                .thenReturn(false);

        mockMvc.perform(
                        get("/api/v1/books/{bookId}", BOOK_ID)
                )
                .andExpect(status().isTooManyRequests())
                .andExpect(jsonPath("$.error.code")
                        .value("TOO_MANY_REQUESTS"));

        verifyNoInteractions(
                bookViewService,
                bookDetailService
        );
    }

    private BookDetailResponse response(
            boolean wished,
            boolean read
    ) {
        return new BookDetailResponse(
                BOOK_ID,
                "9788954699914",
                "데미안",
                "헤르만 헤세",
                "민음사",
                "https://image.example/demian.jpg",
                LocalDate.of(2000, 12, 1),
                "책 소개",
                "목차",
                "저자 소개",
                new BookDetailResponse.GenreInfo(
                        8L,
                        "문학"
                ),
                new BigDecimal("8.50"),
                2,
                5,
                32,
                wished,
                read,
                List.of(
                        new BookDetailResponse.EmotionInfo(
                                2L,
                                "감동적임",
                                new BigDecimal("0.820")
                        )
                ),
                List.of(
                        new BookDetailResponse.HashtagInfo(
                                9L,
                                "인생책",
                                12L
                        )
                )
        );
    }
}