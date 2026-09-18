package com.shiori.review.service;

import com.shiori.book.entity.Book;
import com.shiori.book.entity.BookEmotion;
import com.shiori.book.entity.BookEmotionId;
import com.shiori.book.entity.ShelfStatus;
import com.shiori.book.entity.UserBook;
import com.shiori.book.repository.BookEmotionRepository;
import com.shiori.book.repository.BookRepository;
import com.shiori.book.repository.UserBookRepository;
import com.shiori.emotion.repository.EmotionRepository;
import com.shiori.genre.repository.GenreRepository;
import com.shiori.global.exception.BusinessException;
import com.shiori.global.exception.ErrorCode;
import com.shiori.review.dto.request.ReviewCreateRequest;
import com.shiori.review.entity.Hashtag;
import com.shiori.review.entity.Review;
import com.shiori.review.entity.ReviewStatus;
import com.shiori.review.repository.HashtagRepository;
import com.shiori.review.repository.ReviewRepository;
import com.shiori.user.entity.Gender;
import com.shiori.user.entity.User;
import com.shiori.user.repository.UserRepository;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

@SpringBootTest
@Transactional
class PublishServiceTest {

    @Autowired
    private ReviewPublishService service;
    @Autowired
    private ReviewDraftCommandService draftService;
    @Autowired
    private ReviewRepository reviewRepository;
    @Autowired
    private UserBookRepository userBookRepository;
    @Autowired
    private BookRepository bookRepository;
    @Autowired
    private BookEmotionRepository bookEmotionRepository;
    @Autowired
    private UserRepository userRepository;
    @Autowired
    private GenreRepository genreRepository;
    @Autowired
    private EmotionRepository emotionRepository;
    @Autowired
    private HashtagRepository hashtagRepository;
    @Autowired
    private EntityManager entityManager;

    @Test
    void publishesDraftAndMarksBookRead() {
        User user = createUser();
        Book book = createBook();
        String tagName = "publish-" + UUID.randomUUID().toString().substring(0, 8);
        Long draftId = createDraft(user, book, tagName);

        service.publish(user.getId(), draftId, publishRequest(book, tagName));
        entityManager.flush();
        entityManager.clear();

        Review review = reviewRepository.findById(draftId).orElseThrow();
        Book savedBook = bookRepository.findById(book.getId()).orElseThrow();
        UserBook entry = userBookRepository.findByUser_IdAndBook_Id(user.getId(), book.getId())
                .orElseThrow();
        Hashtag tag = hashtagRepository.findByName(tagName).orElseThrow();

        assertEquals(ReviewStatus.PUBLISHED, review.getStatus());
        assertNotNull(review.getPublishedAt());
        assertEquals(ShelfStatus.READ, entry.getShelfStatus());
        assertEquals(review.getPublishedAt().toInstant(), entry.getReadAt().toInstant());
        assertEquals(1, savedBook.getReadCount());
        assertEquals(1, savedBook.getReviewCount());
        assertEquals(1, savedBook.getRatingCount());
        assertEquals(8, savedBook.getRatingSum());
        assertEquals(1, tag.getUsageCount());
        Long emotionId = emotionRepository.findAllByOrderByDisplayOrderAsc().getFirst().getId();
        BookEmotion score = bookEmotionRepository.findById(
                new BookEmotionId(book.getId(), emotionId)).orElseThrow();
        assertEquals(new BigDecimal("1.000"), score.getReviewRatio());
        assertEquals(new BigDecimal("1.000"), score.getMergedScore());
        assertEquals(1, score.getReviewSample());
    }

    @Test
    void createsPublishedReviewWithoutDraft() {
        User user = createUser();
        Book book = createBook();
        String tagName = "publish-" + UUID.randomUUID().toString().substring(0, 8);

        Long reviewId = service.createPublished(
                user.getId(), publishRequest(book, tagName)
        ).id();
        entityManager.flush();
        entityManager.clear();

        Review review = reviewRepository.findById(reviewId).orElseThrow();
        Book savedBook = bookRepository.findById(book.getId()).orElseThrow();
        UserBook entry = userBookRepository.findByUser_IdAndBook_Id(
                user.getId(), book.getId()
        ).orElseThrow();
        assertEquals(ReviewStatus.PUBLISHED, review.getStatus());
        assertEquals(1, savedBook.getReviewCount());
        assertEquals(ShelfStatus.READ, entry.getShelfStatus());
        Long emotionId = emotionRepository.findAllByOrderByDisplayOrderAsc().getFirst().getId();
        BookEmotion score = bookEmotionRepository.findById(
                new BookEmotionId(book.getId(), emotionId)).orElseThrow();
        assertEquals(new BigDecimal("1.000"), score.getReviewRatio());
    }

    @Test
    void rejectsOtherAuthorsDraft() {
        User author = createUser();
        User other = createUser();
        Book book = createBook();
        String tagName = "publish-" + UUID.randomUUID().toString().substring(0, 8);
        Long draftId = createDraft(author, book, tagName);

        BusinessException exception = assertThrows(BusinessException.class,
                () -> service.publish(other.getId(), draftId, publishRequest(book, tagName)));

        assertEquals(ErrorCode.FORBIDDEN, exception.getErrorCode());
        assertEquals(ReviewStatus.DRAFT, reviewRepository.findById(draftId).orElseThrow().getStatus());
        assertEquals(0, bookRepository.findById(book.getId()).orElseThrow().getReadCount());
    }

    @Test
    void rejectsSecondPublishedReviewOfSameBook() {
        User user = createUser();
        Book book = createBook();
        String firstTag = "publish-" + UUID.randomUUID().toString().substring(0, 8);
        String secondTag = "publish-" + UUID.randomUUID().toString().substring(0, 8);
        Long firstId = createDraft(user, book, firstTag);
        Long secondId = createDraft(user, book, secondTag);

        service.publish(user.getId(), firstId, publishRequest(book, firstTag));
        entityManager.flush();

        BusinessException exception = assertThrows(BusinessException.class,
                () -> service.publish(user.getId(), secondId, publishRequest(book, secondTag)));

        assertEquals(ErrorCode.DUPLICATE_REVIEW, exception.getErrorCode());
    }

    private ReviewCreateRequest publishRequest(Book book, String tagName) {
        Long emotionId = emotionRepository.findAllByOrderByDisplayOrderAsc().getFirst().getId();
        return new ReviewCreateRequest(
                "발행 제목", "발행 본문", book.getId(), null, (short) 8,
                List.of(emotionId), List.of(tagName), null, null, ReviewStatus.PUBLISHED
        );
    }

    private Long createDraft(User user, Book book, String tagName) {
        Long emotionId = emotionRepository.findAllByOrderByDisplayOrderAsc().getFirst().getId();
        ReviewCreateRequest request = new ReviewCreateRequest(
                "리뷰 제목", "리뷰 본문", book.getId(), null, (short) 8,
                List.of(emotionId), List.of(tagName), null, null, ReviewStatus.DRAFT
        );
        return draftService.createDraft(user.getId(), request).id();
    }

    private User createUser() {
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        return userRepository.saveAndFlush(User.createLocal(
                "publish-" + suffix + "@example.com", "encoded-password",
                "publish-" + suffix, (short) 2000, Gender.NONE, 5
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
