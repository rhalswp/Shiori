package com.shiori.review.service;

import com.shiori.book.entity.Book;
import com.shiori.book.repository.BookRepository;
import com.shiori.emotion.repository.EmotionRepository;
import com.shiori.genre.repository.GenreRepository;
import com.shiori.global.exception.BusinessException;
import com.shiori.global.exception.ErrorCode;
import com.shiori.review.dto.request.ReviewCreateRequest;
import com.shiori.review.entity.Review;
import com.shiori.review.entity.ReviewStatus;
import com.shiori.review.repository.ReviewBookmarkRepository;
import com.shiori.review.repository.ReviewRepository;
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
import static org.junit.jupiter.api.Assertions.assertThrows;

@SpringBootTest
@Transactional
class ReviewBookmarkServiceTest {

    @Autowired
    private ReviewBookmarkService service;
    @Autowired
    private ReviewPublishService publishService;
    @Autowired
    private ReviewBookmarkRepository bookmarkRepository;
    @Autowired
    private ReviewRepository reviewRepository;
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
    void savingTwiceKeepsOneBookmarkAndOneCount() {
        User author = createUser();
        User reader = createUser();
        Long reviewId = createPublishedReview(author);

        assertEquals(1, service.save(reader.getId(), reviewId));
        assertEquals(1, service.save(reader.getId(), reviewId));
        assertEquals(1, bookmarkRepository.count());
        assertEquals(1, reviewRepository.findById(reviewId).orElseThrow().getBookmarkCount());
    }

    @Test
    void draftCannotBeBookmarked() {
        User author = createUser();
        User reader = createUser();
        Review draft = reviewRepository.saveAndFlush(Review.draft(author));

        BusinessException error = assertThrows(BusinessException.class,
                () -> service.save(reader.getId(), draft.getId()));

        assertEquals(ErrorCode.REVIEW_NOT_FOUND, error.getErrorCode());
        assertEquals(0, bookmarkRepository.count());
    }

    @Test
    void deletedReviewAndInactiveUserAreRejected() {
        User author = createUser();
        User reader = createUser();
        Long reviewId = createPublishedReview(author);
        entityManager.createNativeQuery("UPDATE reviews SET deleted_at = now() WHERE id = :id")
                .setParameter("id", reviewId)
                .executeUpdate();
        entityManager.clear();

        BusinessException deleted = assertThrows(BusinessException.class,
                () -> service.save(reader.getId(), reviewId));
        assertEquals(ErrorCode.RESOURCE_DELETED, deleted.getErrorCode());

        entityManager.createNativeQuery("UPDATE users SET deleted_at = now() WHERE id = :id")
                .setParameter("id", reader.getId())
                .executeUpdate();
        entityManager.clear();
        BusinessException inactive = assertThrows(BusinessException.class,
                () -> service.save(reader.getId(), reviewId));
        assertEquals(ErrorCode.UNAUTHORIZED, inactive.getErrorCode());
        assertEquals(0, bookmarkRepository.count());
    }

    private Long createPublishedReview(User author) {
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        Book book = bookRepository.saveAndFlush(Book.create(
                "978" + suffix, "저장할 도서", "작가", null, null, null, null,
                genreRepository.findAll().getFirst()));
        Long emotionId = emotionRepository.findAllByOrderByDisplayOrderAsc().getFirst().getId();
        return publishService.createPublished(author.getId(), new ReviewCreateRequest(
                "저장할 리뷰", "본문", book.getId(), null, (short) 8,
                List.of(emotionId), null, null, null, ReviewStatus.PUBLISHED
        )).id();
    }

    private User createUser() {
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        return userRepository.saveAndFlush(User.createLocal(
                "bookmark-" + suffix + "@example.com", "encoded-password",
                "bookmark-" + suffix, (short) 2000, Gender.NONE, 5));
    }
}
