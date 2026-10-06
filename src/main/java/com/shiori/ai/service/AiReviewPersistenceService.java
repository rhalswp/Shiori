package com.shiori.ai.service;

import com.shiori.ai.config.AiReviewProperties;
import com.shiori.ai.dto.response.AiReviewGenerationResponse;
import com.shiori.ai.support.AiReviewResultValidator;
import com.shiori.book.entity.Book;
import com.shiori.book.entity.BookAnalysisStatus;
import com.shiori.book.repository.BookRepository;
import com.shiori.book.repository.BookStatsRepository;
import com.shiori.book.service.BookEmotionStatsService;
import com.shiori.emotion.entity.Emotion;
import com.shiori.emotion.repository.EmotionRepository;
import com.shiori.review.entity.Review;
import com.shiori.review.entity.ReviewStatus;
import com.shiori.review.repository.ReviewRepository;
import com.shiori.review.service.EmotionService;
import com.shiori.search.event.ReviewSearchIndexChangedEvent;
import com.shiori.search.service.SearchIndexTaskEnqueueService;
import com.shiori.user.entity.User;
import com.shiori.user.entity.UserRole;
import com.shiori.user.repository.UserRepository;
import jakarta.persistence.EntityManager;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class AiReviewPersistenceService {

    private final AiReviewProperties properties;
    private final UserRepository userRepository;
    private final BookRepository bookRepository;
    private final ReviewRepository reviewRepository;
    private final EmotionRepository emotionRepository;
    private final EmotionService emotionService;
    private final AiReviewResultValidator resultValidator;
    private final BookStatsRepository bookStatsRepository;
    private final BookEmotionStatsService emotionStatsService;
    private final SearchIndexTaskEnqueueService indexTaskService;
    private final ApplicationEventPublisher eventPublisher;
    private final EntityManager entityManager;

    @Transactional
    public Long createReview(Long bookId, AiReviewGenerationResponse result) {
        Long accountId = properties.accountId();

        if (accountId == null || accountId <= 0) {
            throw new IllegalStateException(
                    "AI 계정 ID를 설정해 주세요."
            );
        }

        User account = userRepository.findByIdForUpdate(accountId)
                .orElseThrow(() -> new IllegalStateException(
                        "AI 계정을 찾을 수 없습니다."
                ));

        if (account.getRole() != UserRole.AI
                || account.getDeletedAt() != null) {
            throw new IllegalStateException(
                    "사용 가능한 AI 전용 계정이 아닙니다."
            );
        }

        Book book = bookRepository.findForUpdate(bookId)
                .orElseThrow(() -> new IllegalStateException(
                        "AI 리뷰를 저장할 도서를 찾을 수 없습니다."
                ));

        if (book.getAiAnalysisStatus()
                != BookAnalysisStatus.PROCESSING) {
            throw new IllegalStateException(
                    "AI 처리 중인 도서만 결과를 저장할 수 있습니다."
            );
        }

        if (result == null
                || result.status() != AiReviewGenerationResponse.Status.SUCCESS) {
            throw new IllegalArgumentException(
                    "성공한 AI 생성 결과만 저장할 수 있습니다."
            );
        }

        Set<Long> emotionIds = emotionRepository.findAll()
                .stream()
                .map(Emotion::getId)
                .collect(Collectors.toSet());

        resultValidator.validate(result, emotionIds);

        if (reviewRepository
                .existsByUser_IdAndBook_IdAndStatusAndDeletedAtIsNull(
                        accountId,
                        bookId,
                        ReviewStatus.PUBLISHED
                )) {
            throw new IllegalStateException(
                    "해당 도서의 AI 리뷰가 이미 존재합니다."
            );
        }

        Review review = Review.draft(account);

        review.writeDraft(
                book,
                result.title(),
                result.content(),
                result.rating(),
                emotionService.resolve(result.emotionIds()),
                Set.of(),
                book.getThumbnailUrl()
        );

        review.publish(OffsetDateTime.now(ZoneOffset.UTC));

        Review saved = reviewRepository.saveAndFlush(review);

        bookStatsRepository.incrementPublishedReviewStats(
                bookId,
                result.rating()
        );

        // 벌크 갱신된 집계값을 엔티티에 반영해 덮어쓰기를 방지한다.
        entityManager.refresh(book);

        emotionStatsService.applyAiScores(
                book,
                result.emotionScores().stream()
                        .collect(Collectors.toMap(
                                AiReviewGenerationResponse.EmotionScore::emotionId,
                                AiReviewGenerationResponse.EmotionScore::score
                        ))
        );

        book.completeAiAnalysis();

        indexTaskService.enqueueReviewChange(
                saved.getId(),
                bookId,
                accountId
        );

        eventPublisher.publishEvent(
                new ReviewSearchIndexChangedEvent(
                        saved.getId(),
                        bookId,
                        accountId
                )
        );

        return saved.getId();
    }
}
