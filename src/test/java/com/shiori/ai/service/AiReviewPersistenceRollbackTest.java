package com.shiori.ai.service;

import com.shiori.ai.config.AiReviewProperties;
import com.shiori.ai.dto.response.AiReviewGenerationResponse;
import com.shiori.book.entity.Book;
import com.shiori.book.entity.BookAnalysisStatus;
import com.shiori.book.repository.BookEmotionRepository;
import com.shiori.book.repository.BookRepository;
import com.shiori.book.service.BookEmotionStatsService;
import com.shiori.emotion.repository.EmotionRepository;
import com.shiori.genre.repository.GenreRepository;
import com.shiori.review.entity.ReviewStatus;
import com.shiori.review.repository.ReviewRepository;
import com.shiori.user.entity.Gender;
import com.shiori.user.entity.User;
import com.shiori.user.entity.UserRole;
import com.shiori.user.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;

@SpringBootTest
class AiReviewPersistenceRollbackTest {

    private final AiReviewPersistenceService service;
    private final UserRepository userRepository;
    private final BookRepository bookRepository;
    private final ReviewRepository reviewRepository;
    private final BookEmotionRepository bookEmotionRepository;
    private final EmotionRepository emotionRepository;
    private final GenreRepository genreRepository;
    private final TransactionTemplate transaction;

    @MockitoBean
    private AiReviewProperties properties;

    @MockitoBean
    private BookEmotionStatsService emotionStatsService;

    @Autowired
    AiReviewPersistenceRollbackTest(
            AiReviewPersistenceService service,
            UserRepository userRepository,
            BookRepository bookRepository,
            ReviewRepository reviewRepository,
            BookEmotionRepository bookEmotionRepository,
            EmotionRepository emotionRepository,
            GenreRepository genreRepository,
            PlatformTransactionManager transactionManager
    ) {
        this.service = service;
        this.userRepository = userRepository;
        this.bookRepository = bookRepository;
        this.reviewRepository = reviewRepository;
        this.bookEmotionRepository = bookEmotionRepository;
        this.emotionRepository = emotionRepository;
        this.genreRepository = genreRepository;
        this.transaction = new TransactionTemplate(transactionManager);
    }

    @Test
    void rollsBackReviewAndRatingWhenEmotionPersistenceFails() {
        Fixture fixture = transaction.execute(status -> createFixture());

        assertThat(fixture).isNotNull();

        try {
            when(properties.accountId())
                    .thenReturn(fixture.accountId());

            doThrow(new IllegalStateException("감정 저장 실패"))
                    .when(emotionStatsService)
                    .applyAiScores(any(Book.class), anyMap());

            AiReviewGenerationResponse result =
                    new AiReviewGenerationResponse(
                            AiReviewGenerationResponse.Status.SUCCESS,
                            "롤백 테스트 제목",
                            "가".repeat(500),
                            (short) 8,
                            List.of(fixture.emotionIds().getFirst()),
                            fixture.emotionIds().stream()
                                    .map(id -> new AiReviewGenerationResponse.EmotionScore(
                                            id,
                                            new BigDecimal("0.700")
                                    ))
                                    .toList()
                    );

            assertThrows(IllegalStateException.class,
                    () -> service.createReview(fixture.bookId(), result));

            verify(emotionStatsService)
                    .applyAiScores(any(Book.class), anyMap());

            transaction.executeWithoutResult(status -> {
                Book book = bookRepository
                        .findById(fixture.bookId())
                        .orElseThrow();

                assertThat(book.getReviewCount()).isZero();
                assertThat(book.getRatingCount()).isZero();
                assertThat(book.getRatingSum()).isZero();
                assertThat(book.getAiAnalysisStatus())
                        .isEqualTo(BookAnalysisStatus.PROCESSING);

                assertThat(reviewRepository
                        .countByBook_IdAndStatusAndDeletedAtIsNull(
                                fixture.bookId(),
                                ReviewStatus.PUBLISHED
                        )).isZero();

                assertThat(bookEmotionRepository
                        .findByBook_Id(fixture.bookId())).isEmpty();
            });
        } finally {
            transaction.executeWithoutResult(status -> {
                bookEmotionRepository.deleteAll(
                        bookEmotionRepository.findByBook_Id(fixture.bookId())
                );
                reviewRepository.deleteAll(
                        reviewRepository.findSearchableReviewsByBookId(
                                fixture.bookId(),
                                ReviewStatus.PUBLISHED
                        )
                );
                bookRepository.deleteById(fixture.bookId());
                userRepository.deleteById(fixture.accountId());
            });
        }
    }

    private Fixture createFixture() {
        String suffix = UUID.randomUUID()
                .toString()
                .substring(0, 8);

        User account = User.createLocal(
                "rollback-" + suffix + "@example.com",
                "unused-test-password",
                "rollback-" + suffix,
                (short) 2000,
                Gender.NONE,
                1
        );

        ReflectionTestUtils.setField(account, "role", UserRole.AI);
        userRepository.saveAndFlush(account);

        Book book = Book.create(
                "rollback-" + suffix,
                "롤백 테스트 도서",
                "테스트 저자",
                null,
                null,
                "테스트 책소개",
                null,
                genreRepository.findByCode((short) 8).orElseThrow()
        );

        book.startAiAnalysis();
        bookRepository.saveAndFlush(book);

        List<Long> emotionIds = emotionRepository
                .findAllByOrderByDisplayOrderAsc()
                .stream()
                .map(emotion -> emotion.getId())
                .toList();

        return new Fixture(account.getId(), book.getId(), emotionIds);
    }

    private record Fixture(
            Long accountId,
            Long bookId,
            List<Long> emotionIds
    ) {
    }
}