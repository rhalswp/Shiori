package com.shiori.book.service;

import com.shiori.book.entity.Book;
import com.shiori.book.entity.BookEmotion;
import com.shiori.book.repository.BookEmotionRepository;
import com.shiori.emotion.entity.Emotion;
import com.shiori.review.entity.ReviewStatus;
import com.shiori.review.repository.ReviewRepository;
import com.shiori.book.repository.BookRepository;
import jakarta.persistence.EntityManager;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

@Service
public class BookEmotionStatsService {

    private final BookRepository bookRepository;
    private final BookEmotionRepository emotionRepository;
    private final ReviewRepository reviewRepository;
    private final EntityManager entityManager;

    public BookEmotionStatsService(
            BookRepository bookRepository,
            BookEmotionRepository emotionRepository,
            ReviewRepository reviewRepository,
            EntityManager entityManager
    ) {
        this.bookRepository = bookRepository;
        this.emotionRepository = emotionRepository;
        this.reviewRepository = reviewRepository;
        this.entityManager = entityManager;
    }

    /** 삭제되지 않은 발행 리뷰를 기준으로 감정 점수를 다시 계산한다. */
    @Transactional
    public void refresh(Book book) {
        Objects.requireNonNull(book);

        Book lockedBook =
                bookRepository.findForUpdate(
                                book.getId()
                        )
                        .orElseThrow(
                                () -> new IllegalStateException(
                                        "감정 통계를 계산할 도서를 찾을 수 없습니다."
                                )
                        );

        entityManager.flush();

        int total = Math.toIntExact(
                reviewRepository
                        .countByBook_IdAndStatusAndDeletedAtIsNull(
                                book.getId(),
                                ReviewStatus.PUBLISHED
                        )
        );

        Map<Long, Integer> counts = new HashMap<>();

        for (ReviewRepository.EmotionCount count
                : reviewRepository.countEmotions(
                book.getId(),
                ReviewStatus.PUBLISHED
        )) {
            counts.put(
                    count.getEmotionId(),
                    Math.toIntExact(
                            count.getPickedCount()
                    )
            );
        }

        Map<Long, BookEmotion> scores =
                emotionRepository
                        .findByBook_Id(book.getId())
                        .stream()
                        .collect(
                                Collectors.toMap(
                                        score -> score
                                                .getId()
                                                .getEmotionId(),
                                        score -> score
                                )
                        );

        for (Long emotionId : counts.keySet()) {
            scores.computeIfAbsent(
                    emotionId,
                    id -> createScore(
                            lockedBook,
                            id
                    )
            );
        }

        scores.forEach(
                (emotionId, score) ->
                        score.updateFromReviews(
                                counts.getOrDefault(
                                        emotionId,
                                        0
                                ),
                                total
                        )
        );
    }

    private BookEmotion createScore(
            Book book,
            Long emotionId
    ) {
        Emotion emotion = entityManager.getReference(
                Emotion.class,
                emotionId
        );

        return emotionRepository.save(
                BookEmotion.create(
                        book,
                        emotion
                )
        );
    }
}