package com.shiori.review.controller;

import com.shiori.book.entity.Book;
import com.shiori.book.repository.BookRepository;
import com.shiori.emotion.repository.EmotionRepository;
import com.shiori.genre.repository.GenreRepository;
import com.shiori.global.security.jwt.JwtTokenProvider;
import com.shiori.review.dto.request.ReviewCreateRequest;
import com.shiori.review.entity.Review;
import com.shiori.review.entity.ReviewImage;
import com.shiori.review.entity.ReviewStatus;
import com.shiori.review.service.ReviewDraftCommandService;
import com.shiori.review.service.ReviewPublishService;
import com.shiori.user.entity.Gender;
import com.shiori.user.entity.User;
import com.shiori.user.repository.UserRepository;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class ReviewDetailApiTest {

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private ReviewDraftCommandService draftService;
    @Autowired
    private ReviewPublishService publishService;
    @Autowired
    private JwtTokenProvider tokenProvider;
    @Autowired
    private UserRepository userRepository;
    @Autowired
    private BookRepository bookRepository;
    @Autowired
    private GenreRepository genreRepository;
    @Autowired
    private EmotionRepository emotionRepository;
    @Autowired
    private EntityManager entityManager;

    @Test
    void detailReturnsImagesInDisplayOrder() throws Exception {
        User author = createUser();
        Long reviewId = draftService.createDraft(author.getId(), new ReviewCreateRequest(
                "사진 임시 글", null, null, null, null,
                null, null, null, null, ReviewStatus.DRAFT
        )).id();
        Review review = entityManager.find(Review.class, reviewId);
        ReviewImage second = ReviewImage.uploaded(author, "https://example.com/second.jpg");
        second.attachTo(review, 1, false);
        entityManager.persist(second);
        ReviewImage first = ReviewImage.uploaded(author, "https://example.com/first.jpg");
        first.attachTo(review, 0, true);
        entityManager.persist(first);
        entityManager.flush();
        entityManager.clear();
        String token = tokenProvider.createAccessToken(
                author.getId().toString(), author.getRole().name());

        mockMvc.perform(get("/api/v1/reviews/{reviewId}", reviewId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.images[0].imageUrl")
                        .value("https://example.com/first.jpg"))
                .andExpect(jsonPath("$.data.images[0].isThumbnail").value(true))
                .andExpect(jsonPath("$.data.images[0].displayOrder").value(0))
                .andExpect(jsonPath("$.data.images[1].imageUrl")
                        .value("https://example.com/second.jpg"));
    }

    @Test
    void publishedReviewIsPublic() throws Exception {
        User user = createUser();
        Book book = createBook();
        Long emotionId = emotionRepository.findAllByOrderByDisplayOrderAsc().getFirst().getId();
        Long reviewId = publishService.createPublished(user.getId(), new ReviewCreateRequest(
                "공개 제목", "공개 본문", book.getId(), null, (short) 9,
                List.of(emotionId), null, null, null, ReviewStatus.PUBLISHED
        )).id();

        mockMvc.perform(get("/api/v1/reviews/{reviewId}", reviewId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.title").value("공개 제목"))
                .andExpect(jsonPath("$.data.book.id").value(book.getId()))
                .andExpect(jsonPath("$.data.isMine").value(false));
    }

    @Test
    void draftIsVisibleOnlyToItsAuthor() throws Exception {
        User author = createUser();
        User other = createUser();
        Long reviewId = draftService.createDraft(author.getId(), new ReviewCreateRequest(
                "임시 제목", "임시 본문", null, null, null,
                null, null, null, null, ReviewStatus.DRAFT
        )).id();
        String authorToken = tokenProvider.createAccessToken(
                author.getId().toString(), author.getRole().name());
        String otherToken = tokenProvider.createAccessToken(
                other.getId().toString(), other.getRole().name());

        mockMvc.perform(get("/api/v1/reviews/{reviewId}", reviewId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + authorToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content").value("임시 본문"));

        mockMvc.perform(get("/api/v1/reviews/{reviewId}", reviewId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + otherToken))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/v1/reviews/{reviewId}", reviewId))
                .andExpect(status().isUnauthorized());
    }

    private User createUser() {
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        return userRepository.saveAndFlush(User.createLocal(
                "view-" + suffix + "@example.com", "encoded-password",
                "view-" + suffix, (short) 2000, Gender.NONE, 5
        ));
    }

    private Book createBook() {
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        return bookRepository.saveAndFlush(Book.create(
                "978" + suffix, "공개 도서", "작가", null, null, null, null,
                genreRepository.findAll().getFirst()
        ));
    }
}
