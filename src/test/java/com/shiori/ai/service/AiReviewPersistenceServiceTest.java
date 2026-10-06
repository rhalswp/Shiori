package com.shiori.ai.service;

import com.shiori.ai.config.AiReviewProperties;
import com.shiori.ai.dto.response.AiReviewGenerationResponse;
import com.shiori.book.entity.Book;
import com.shiori.book.repository.BookEmotionRepository;
import com.shiori.book.repository.BookRepository;
import com.shiori.book.repository.UserBookRepository;
import com.shiori.emotion.repository.EmotionRepository;
import com.shiori.genre.repository.GenreRepository;
import com.shiori.review.entity.ReviewStatus;
import com.shiori.review.repository.ReviewRepository;
import com.shiori.user.entity.Gender;
import com.shiori.user.entity.User;
import com.shiori.user.entity.UserRole;
import com.shiori.user.repository.UserRepository;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

@SpringBootTest
@Transactional
class AiReviewPersistenceServiceTest {

    private final AiReviewPersistenceService service;
    private final UserRepository userRepository;
    private final BookRepository bookRepository;
    private final ReviewRepository reviewRepository;
    private final BookEmotionRepository bookEmotionRepository;
    private final EmotionRepository emotionRepository;
    private final GenreRepository genreRepository;
    private final UserBookRepository userBookRepository;
    private final EntityManager entityManager;

    @MockitoBean
    private AiReviewProperties properties;

    @Autowired
    AiReviewPersistenceServiceTest(
            AiReviewPersistenceService service,
            UserRepository userRepository,
            BookRepository bookRepository,
            ReviewRepository reviewRepository,
            BookEmotionRepository bookEmotionRepository,
            EmotionRepository emotionRepository,
            GenreRepository genreRepository,
            UserBookRepository userBookRepository,
            EntityManager entityManager
    ) {
        this.service = service;
        this.userRepository = userRepository;
        this.bookRepository = bookRepository;
        this.reviewRepository = reviewRepository;
        this.bookEmotionRepository = bookEmotionRepository;
        this.emotionRepository = emotionRepository;
        this.genreRepository = genreRepository;
        this.userBookRepository = userBookRepository;
        this.entityManager = entityManager;
    }

    @Test
    void savesReviewScoresAndCompletionWithoutCreatingReadEntry() {
        String suffix = UUID.randomUUID()
                .toString()
                .substring(0, 8);

        User account = User.createLocal(
                "ai-test-" + suffix + "@example.com",
                "unused-test-password",
                "ai-test-" + suffix,
                (short) 2000,
                Gender.NONE,
                1
        );

        ReflectionTestUtils.setField(account, "role", UserRole.AI);
        userRepository.saveAndFlush(account);

        when(properties.accountId()).thenReturn(account.getId());

        Book book = Book.create(
                "ai-test-" + suffix,
                "AI 저장 테스트 도서",
                "테스트 저자",
                null,
                "https://example.com/cover.jpg",
                "테스트 책소개",
                null,
                genreRepository.findByCode((short) 8).orElseThrow()
        );

        book.startAiAnalysis();
        bookRepository.saveAndFlush(book);

        var emotions = emotionRepository
                .findAllByOrderByDisplayOrderAsc();

        Long selectedEmotionId = emotions.getFirst().getId();

        AiReviewGenerationResponse result = new AiReviewGenerationResponse(
                AiReviewGenerationResponse.Status.SUCCESS,
                "AI가 생성한 테스트 제목",
                "가".repeat(500),
                (short) 8,
                List.of(selectedEmotionId),
                emotions.stream()
                        .map(emotion -> new AiReviewGenerationResponse.EmotionScore(
                                emotion.getId(),
                                new BigDecimal("0.700")
                        ))
                        .toList()
        );

        Long reviewId = service.createReview(book.getId(), result);
        Long bookId = book.getId();
        Long accountId = account.getId();

        entityManager.flush();
        entityManager.clear();

        var savedReview = reviewRepository
                .findById(reviewId)
                .orElseThrow();

        assertThat(savedReview.getUser().getId())
                .isEqualTo(accountId);
        assertThat(savedReview.getBook().getId())
                .isEqualTo(bookId);
        assertThat(savedReview.getTitle())
                .isEqualTo(result.title());
        assertThat(savedReview.getStatus())
                .isEqualTo(ReviewStatus.PUBLISHED);
        assertThat(savedReview.getEmotions())
                .extracting(emotion -> emotion.getId())
                .containsExactly(selectedEmotionId);
        assertThat(savedReview.getHashtags()).isEmpty();

        Book savedBook = bookRepository.findById(bookId)
                .orElseThrow();

        assertThat(savedBook.getAiAnalysisStatus().name())
                .isEqualTo("COMPLETED");
        assertThat(savedBook.getReviewCount()).isEqualTo(1);
        assertThat(savedBook.getRatingCount()).isEqualTo(1);
        assertThat(savedBook.getRatingSum()).isEqualTo(8);
        assertThat(savedBook.getReadCount()).isZero();

        assertThat(userBookRepository.findByUser_IdAndBook_Id(
                accountId,
                bookId
        )).isEmpty();

        var scores = bookEmotionRepository.findByBook_Id(bookId);

        assertThat(scores).hasSize(emotions.size());

        scores.forEach(score -> {
            assertThat(score.getAiScore())
                    .isEqualByComparingTo("0.700");
            assertThat(score.getReviewRatio())
                    .isEqualByComparingTo("0");
            assertThat(score.getReviewSample()).isZero();
            assertThat(score.getMergedScore())
                    .isEqualByComparingTo("0.700");
        });
    }
}
