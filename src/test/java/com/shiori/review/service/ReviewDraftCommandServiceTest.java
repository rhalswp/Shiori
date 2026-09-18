package com.shiori.review.service;

import com.shiori.book.entity.Book;
import com.shiori.book.repository.BookRepository;
import com.shiori.emotion.entity.Emotion;
import com.shiori.emotion.repository.EmotionRepository;
import com.shiori.genre.repository.GenreRepository;
import com.shiori.global.exception.BusinessException;
import com.shiori.global.exception.ErrorCode;
import com.shiori.review.dto.request.ReviewCreateRequest;
import com.shiori.review.dto.response.ReviewCreateResponse;
import com.shiori.review.entity.Review;
import com.shiori.review.entity.ReviewStatus;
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
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
@Transactional
class ReviewDraftCommandServiceTest {

    @Autowired
    private ReviewDraftCommandService service;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private ReviewRepository reviewRepository;

    @Autowired
    private BookRepository bookRepository;

    @Autowired
    private EmotionRepository emotionRepository;

    @Autowired
    private GenreRepository genreRepository;

    @Autowired
    private EntityManager entityManager;

    @Test
    void savesBasicDraftForItsAuthor() {
        User user = createUser();
        ReviewCreateRequest request = new ReviewCreateRequest(
                "읽는 중인 책", "작성 중인 본문", null, null, (short) 8,
                null, null, null, null, ReviewStatus.DRAFT
        );

        ReviewCreateResponse response = service.createDraft(user.getId(), request);
        entityManager.flush();
        entityManager.clear();

        Review saved = reviewRepository.findById(response.id()).orElseThrow();
        assertNotNull(response.id());
        assertEquals(ReviewStatus.DRAFT, response.status());
        assertEquals(user.getId(), saved.getUser().getId());
        assertEquals("읽는 중인 책", saved.getTitle());
        assertEquals("작성 중인 본문", saved.getContent());
        assertEquals((short) 8, saved.getRating());
    }

    @Test
    void rejectsFieldsThatWouldOtherwiseBeSilentlyLost() {
        User user = createUser();
        ReviewCreateRequest request = new ReviewCreateRequest(
                "제목", null, null, null, null,
                null, List.of("독서"), null, null, ReviewStatus.DRAFT
        );

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> service.createDraft(user.getId(), request)
        );

        assertEquals(ErrorCode.INVALID_INPUT, exception.getErrorCode());
        assertTrue(exception.getFields().containsKey("hashtags"));
    }

    @Test
    void savesSelectedBookInDraft() {
        User user = createUser();
        Book book = bookRepository.saveAndFlush(Book.create(
                "9780000000001",
                "테스트 도서",
                "작가",
                null,
                null,
                null,
                null,
                genreRepository.findAll().getFirst()
        ));
        ReviewCreateRequest request = new ReviewCreateRequest(
                "책을 고른 글", null, book.getId(), null, null,
                null, null, null, null, ReviewStatus.DRAFT
        );

        ReviewCreateResponse response = service.createDraft(user.getId(), request);
        entityManager.flush();
        entityManager.clear();

        Review saved = reviewRepository.findById(response.id()).orElseThrow();
        assertEquals(book.getId(), saved.getBook().getId());
    }

    @Test
    void rejectsUnknownBookId() {
        User user = createUser();
        ReviewCreateRequest request = new ReviewCreateRequest(
                "책을 고른 글", null, Long.MAX_VALUE, null, null,
                null, null, null, null, ReviewStatus.DRAFT
        );

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> service.createDraft(user.getId(), request)
        );

        assertEquals(ErrorCode.INVALID_INPUT, exception.getErrorCode());
        assertTrue(exception.getFields().containsKey("bookId"));
    }

    @Test
    void savesSelectedEmotionsInDraft() {
        User user = createUser();
        Emotion emotion = emotionRepository.findAllByOrderByDisplayOrderAsc().getFirst();
        ReviewCreateRequest request = new ReviewCreateRequest(
                "감정을 고른 글", null, null, null, null,
                List.of(emotion.getId()), null, null, null, ReviewStatus.DRAFT
        );

        ReviewCreateResponse response = service.createDraft(user.getId(), request);
        entityManager.flush();
        entityManager.clear();

        Review saved = reviewRepository.findById(response.id()).orElseThrow();
        assertEquals(1, saved.getEmotions().size());
        assertEquals(emotion.getId(), saved.getEmotions().iterator().next().getId());
    }

    @Test
    void rejectsUnknownEmotionId() {
        User user = createUser();
        ReviewCreateRequest request = new ReviewCreateRequest(
                "감정을 고른 글", null, null, null, null,
                List.of(Long.MAX_VALUE), null, null, null, ReviewStatus.DRAFT
        );

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> service.createDraft(user.getId(), request)
        );

        assertEquals(ErrorCode.INVALID_INPUT, exception.getErrorCode());
        assertTrue(exception.getFields().containsKey("emotionIds"));
    }

    private User createUser() {
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        return userRepository.saveAndFlush(User.createLocal(
                "draft-command-" + suffix + "@example.com",
                "encoded-password",
                "draft-" + suffix,
                (short) 2000,
                Gender.NONE,
                5
        ));
    }
}
