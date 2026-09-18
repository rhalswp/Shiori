package com.shiori.review.controller;

import com.shiori.book.entity.Book;
import com.shiori.book.repository.BookRepository;
import com.shiori.emotion.repository.EmotionRepository;
import com.shiori.genre.repository.GenreRepository;
import com.shiori.global.security.jwt.JwtTokenProvider;
import com.shiori.review.dto.request.ReviewCreateRequest;
import com.shiori.review.entity.ReviewStatus;
import com.shiori.review.service.ReviewDraftCommandService;
import com.shiori.user.entity.Gender;
import com.shiori.user.entity.User;
import com.shiori.user.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class PublishApiTest {

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private ReviewDraftCommandService draftService;
    @Autowired
    private JwtTokenProvider jwtTokenProvider;
    @Autowired
    private UserRepository userRepository;
    @Autowired
    private BookRepository bookRepository;
    @Autowired
    private GenreRepository genreRepository;
    @Autowired
    private EmotionRepository emotionRepository;

    @Test
    void createsPublishedReviewWithPost() throws Exception {
        User user = createUser();
        Book book = createBook();
        Long emotionId = emotionRepository.findAllByOrderByDisplayOrderAsc().getFirst().getId();
        String token = jwtTokenProvider.createAccessToken(
                user.getId().toString(), user.getRole().name()
        );

        mockMvc.perform(post("/api/v1/reviews")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title":"새 리뷰","content":"발행 본문","bookId":%d,
                                 "rating":9,"emotionIds":[%d],"status":"PUBLISHED"}
                                """.formatted(book.getId(), emotionId)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.id").isNumber())
                .andExpect(jsonPath("$.data.status").value("PUBLISHED"));
    }

    @Test
    void publishesDraftWithRequestFields() throws Exception {
        User user = createUser();
        Long draftId = createEmptyDraft(user);
        Book book = createBook();
        Long emotionId = emotionRepository.findAllByOrderByDisplayOrderAsc().getFirst().getId();
        String token = jwtTokenProvider.createAccessToken(
                user.getId().toString(), user.getRole().name()
        );

        mockMvc.perform(put("/api/v1/reviews/{reviewId}", draftId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title":"발행 제목","content":"발행 본문","bookId":%d,
                                 "rating":8,"emotionIds":[%d],"status":"PUBLISHED"}
                                """.formatted(book.getId(), emotionId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.id").value(draftId))
                .andExpect(jsonPath("$.data.status").value("PUBLISHED"));
    }

    @Test
    void rejectsMissingPublishFields() throws Exception {
        User user = createUser();
        Long draftId = createEmptyDraft(user);
        String token = jwtTokenProvider.createAccessToken(
                user.getId().toString(), user.getRole().name()
        );

        mockMvc.perform(put("/api/v1/reviews/{reviewId}", draftId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"status":"PUBLISHED"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.fields.review").exists());
    }

    @Test
    void requiresLogin() throws Exception {
        mockMvc.perform(put("/api/v1/reviews/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"status":"PUBLISHED"}
                                """))
                .andExpect(status().isUnauthorized());
    }

    private Long createEmptyDraft(User user) {
        return draftService.createDraft(user.getId(), new ReviewCreateRequest(
                null, null, null, null, null,
                null, null, null, null, ReviewStatus.DRAFT
        )).id();
    }

    private User createUser() {
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        return userRepository.saveAndFlush(User.createLocal(
                "publish-api-" + suffix + "@example.com", "encoded-password",
                "publish-api-" + suffix, (short) 2000, Gender.NONE, 5
        ));
    }

    private Book createBook() {
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        return bookRepository.saveAndFlush(Book.create(
                "978" + suffix, "테스트 도서", "작가", null, null, null, null,
                genreRepository.findAll().getFirst()
        ));
    }
}
