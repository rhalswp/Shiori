package com.shiori.review.controller;

import com.shiori.global.security.jwt.JwtTokenProvider;
import com.shiori.review.entity.Review;
import com.shiori.review.repository.ReviewRepository;
import com.shiori.user.entity.Gender;
import com.shiori.user.entity.User;
import com.shiori.user.repository.UserRepository;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class ReviewDraftControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private ReviewRepository reviewRepository;

    @Autowired
    private EntityManager entityManager;

    @Autowired
    private JwtTokenProvider jwtTokenProvider;

    @Test
    void returnsOnlyAuthenticatedUsersDrafts() throws Exception {
        User owner = createUser();
        User other = createUser();
        saveDraft(owner, "내 임시 글");
        saveDraft(other, "다른 사람의 임시 글");
        String token = jwtTokenProvider.createAccessToken(
                owner.getId().toString(),
                owner.getRole().name()
        );

        mockMvc.perform(get("/api/v1/reviews/drafts")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content.length()").value(1))
                .andExpect(jsonPath("$.data.content[0].title").value("내 임시 글"))
                .andExpect(jsonPath("$.data.content[0].updatedAt").exists());
    }

    @Test
    void limitsDefaultDraftListToTwenty() throws Exception {
        User owner = createUser();
        for (int index = 0; index < 21; index++) {
            saveDraft(owner, "임시 글 " + index);
        }
        String token = jwtTokenProvider.createAccessToken(
                owner.getId().toString(),
                owner.getRole().name()
        );

        mockMvc.perform(get("/api/v1/reviews/drafts")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content.length()").value(20))
                .andExpect(jsonPath("$.data.hasNext").value(true));

        mockMvc.perform(get("/api/v1/reviews/drafts")
                        .param("page", "1")
                        .param("size", "20")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content.length()").value(1))
                .andExpect(jsonPath("$.data.content[0].title").value("임시 글 0"))
                .andExpect(jsonPath("$.data.hasNext").value(false));
    }

    @Test
    void rejectsInvalidPageAndSize() throws Exception {
        User owner = createUser();
        String token = jwtTokenProvider.createAccessToken(
                owner.getId().toString(),
                owner.getRole().name()
        );

        mockMvc.perform(get("/api/v1/reviews/drafts")
                        .param("page", "-1")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.fields.page").exists());

        mockMvc.perform(get("/api/v1/reviews/drafts")
                        .param("size", "51")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.fields.size").exists());
    }

    @Test
    void rejectsDeletedUserWithStillValidToken() throws Exception {
        User owner = createUser();
        saveDraft(owner, "탈퇴 전 임시 글");
        String token = jwtTokenProvider.createAccessToken(
                owner.getId().toString(),
                owner.getRole().name()
        );

        // 유효한 토큰을 유지한 채 DB에서 사용자만 탈퇴 처리한다.
        entityManager.createNativeQuery("UPDATE users SET deleted_at = now() WHERE id = :userId")
                .setParameter("userId", owner.getId())
                .executeUpdate();
        entityManager.clear();

        mockMvc.perform(get("/api/v1/reviews/drafts")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error.code").value("UNAUTHORIZED"));
    }

    @Test
    void updatesDraftThroughPut() throws Exception {
        User owner = createUser();
        Review draft = saveDraft(owner, "수정 전");
        String token = jwtTokenProvider.createAccessToken(
                owner.getId().toString(), owner.getRole().name()
        );

        mockMvc.perform(put("/api/v1/reviews/{reviewId}", draft.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title":"수정 후","content":"새 본문","status":"DRAFT"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.id").value(draft.getId()))
                .andExpect(jsonPath("$.data.status").value("DRAFT"));

        entityManager.flush();
        entityManager.clear();
        Review saved = reviewRepository.findById(draft.getId()).orElseThrow();
        assertEquals("수정 후", saved.getTitle());
        assertEquals("새 본문", saved.getContent());
    }

    @Test
    void rejectsUnauthenticatedRequest() throws Exception {
        mockMvc.perform(get("/api/v1/reviews/drafts"))
                .andExpect(status().isUnauthorized());
    }

    private User createUser() {
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        User user = User.createLocal(
                "draft-" + suffix + "@example.com",
                "encoded-password",
                "draft-" + suffix,
                (short) 2000,
                Gender.NONE,
                5
        );
        return userRepository.saveAndFlush(user);
    }

    private Review saveDraft(User user, String title) {
        Review draft = Review.draft(user);
        draft.writeDraft(null, title, null, null, Set.of(), Set.of(), null);
        return reviewRepository.saveAndFlush(draft);
    }
}
