package com.shiori.review.service;

import com.shiori.book.entity.Book;
import com.shiori.book.repository.BookRepository;
import com.shiori.emotion.repository.EmotionRepository;
import com.shiori.genre.repository.GenreRepository;
import com.shiori.global.exception.BusinessException;
import com.shiori.global.exception.ErrorCode;
import com.shiori.review.dto.request.ReviewCreateRequest;
import com.shiori.review.dto.response.ReviewDetail;
import com.shiori.review.entity.Review;
import com.shiori.review.entity.ReviewImage;
import com.shiori.review.entity.ReviewStatus;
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
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertThrows;

@SpringBootTest
@Transactional
class ReviewDetailTest {

    @Autowired
    private ReviewDetailService service;
    @Autowired
    private ReviewDraftCommandService draftService;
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
    void detailListsAttachedImagesInDisplayOrder() {
        User author = createUser();
        Long reviewId = draftService.createDraft(author.getId(), new ReviewCreateRequest(
                "사진이 있는 임시 글", null, null, null, null,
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

        ReviewDetail detail = service.getDetail(reviewId, author.getId());

        assertEquals(2, detail.images().size());
        assertEquals("https://example.com/first.jpg", detail.images().getFirst().imageUrl());
        assertTrue(detail.images().getFirst().isThumbnail());
        assertEquals(0, detail.images().getFirst().displayOrder());
        assertEquals("https://example.com/second.jpg", detail.images().get(1).imageUrl());
        assertFalse(detail.images().get(1).isThumbnail());
    }

    @Test
    void onlyAuthorCanReadDraft() {
        User owner = createUser();
        Long draftId = draftService.createDraft(owner.getId(), new ReviewCreateRequest(
                "임시 제목", "임시 본문", null, null, null,
                null, null, null, null, ReviewStatus.DRAFT
        )).id();

        ReviewDetail detail = service.getDetail(draftId, owner.getId());

        assertEquals("임시 본문", detail.content());
        assertTrue(detail.isMine());
        assertEquals(ErrorCode.UNAUTHORIZED, assertThrows(BusinessException.class,
                () -> service.getDetail(draftId, null)).getErrorCode());
        assertEquals(ErrorCode.FORBIDDEN, assertThrows(BusinessException.class,
                () -> service.getDetail(draftId, Long.MAX_VALUE)).getErrorCode());
    }

    @Test
    void anyoneCanReadPublishedReview() {
        User author = createUser();
        Book book = createBook();
        Long emotionId = emotionRepository.findAllByOrderByDisplayOrderAsc().getFirst().getId();
        Long reviewId = publishService.createPublished(author.getId(), new ReviewCreateRequest(
                "공개 제목", "공개 본문", book.getId(), null, (short) 9,
                List.of(emotionId), List.of("공개태그"), null, null, ReviewStatus.PUBLISHED
        )).id();
        entityManager.flush();
        entityManager.clear();

        ReviewDetail detail = service.getDetail(reviewId, null);

        assertEquals(ReviewStatus.PUBLISHED, detail.status());
        assertEquals(book.getId(), detail.book().id());
        assertEquals(author.getNickname(), detail.author().nickname());
        assertEquals(emotionId, detail.emotions().getFirst().id());
        assertEquals("공개태그", detail.hashtags().getFirst().name());
        assertTrue(detail.images().isEmpty());
        assertFalse(detail.isMine());
    }

    @Test
    void deletedReviewReturnsGone() {
        User author = createUser();
        Long reviewId = draftService.createDraft(author.getId(), new ReviewCreateRequest(
                "삭제 전", null, null, null, null,
                null, null, null, null, ReviewStatus.DRAFT
        )).id();
        entityManager.flush();
        entityManager.createNativeQuery("UPDATE reviews SET deleted_at = now() WHERE id = :id")
                .setParameter("id", reviewId)
                .executeUpdate();
        entityManager.clear();

        BusinessException exception = assertThrows(BusinessException.class,
                () -> service.getDetail(reviewId, author.getId()));

        assertEquals(ErrorCode.RESOURCE_DELETED, exception.getErrorCode());
    }

    private User createUser() {
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        return userRepository.saveAndFlush(User.createLocal(
                "detail-" + suffix + "@example.com", "encoded-password",
                "detail-" + suffix, (short) 2000, Gender.NONE, 5
        ));
    }

    private Book createBook() {
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        return bookRepository.saveAndFlush(Book.create(
                "978" + suffix, "상세 조회 도서", "작가", null, null, null, null,
                genreRepository.findAll().getFirst()
        ));
    }
}
