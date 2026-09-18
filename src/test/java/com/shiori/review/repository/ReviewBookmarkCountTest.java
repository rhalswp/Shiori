package com.shiori.review.repository;

import com.shiori.book.entity.Book;
import com.shiori.book.repository.BookRepository;
import com.shiori.emotion.repository.EmotionRepository;
import com.shiori.genre.repository.GenreRepository;
import com.shiori.review.dto.request.ReviewCreateRequest;
import com.shiori.review.entity.Review;
import com.shiori.review.entity.ReviewStatus;
import com.shiori.review.service.ReviewPublishService;
import com.shiori.user.entity.Gender;
import com.shiori.user.entity.User;
import com.shiori.user.repository.UserRepository;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;

@SpringBootTest
@Transactional
class ReviewBookmarkCountTest {

    @Autowired
    private ReviewRepository reviewRepository;
    @Autowired
    private ReviewPublishService publishService;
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
    void incrementsPublishedReviewAndSkipsDeletedReview() {
        User author = createUser();
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        Book book = bookRepository.saveAndFlush(Book.create(
                "978" + suffix, "저장 수 테스트 도서", "작가", null, null, null, null,
                genreRepository.findAll().getFirst()));
        Long emotionId = emotionRepository.findAllByOrderByDisplayOrderAsc().getFirst().getId();
        Long reviewId = publishService.createPublished(author.getId(), new ReviewCreateRequest(
                "발행 리뷰", "본문", book.getId(), null, (short) 8,
                List.of(emotionId), null, null, null, ReviewStatus.PUBLISHED
        )).id();

        assertEquals(1, reviewRepository.incrementBookmarkCount(reviewId));
        assertEquals(1, reviewRepository.findById(reviewId).orElseThrow().getBookmarkCount());

        entityManager.createNativeQuery("UPDATE reviews SET deleted_at = now() WHERE id = :id")
                .setParameter("id", reviewId)
                .executeUpdate();
        entityManager.clear();
        assertEquals(0, reviewRepository.incrementBookmarkCount(reviewId));
        assertEquals(1, reviewRepository.findById(reviewId).orElseThrow().getBookmarkCount());
    }

    @Test
    void doesNotIncrementDraft() {
        User author = createUser();
        Review draft = reviewRepository.saveAndFlush(Review.draft(author));

        assertEquals(0, reviewRepository.incrementBookmarkCount(draft.getId()));
        assertEquals(0, reviewRepository.findById(draft.getId()).orElseThrow().getBookmarkCount());
    }

    private User createUser() {
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        return userRepository.saveAndFlush(User.createLocal(
                "count-" + suffix + "@example.com", "encoded-password",
                "count-" + suffix, (short) 2000, Gender.NONE, 5));
    }
}
