package com.shiori.book.service;

import com.shiori.book.entity.Book;
import com.shiori.book.entity.BookEmotion;
import com.shiori.book.repository.BookEmotionRepository;
import com.shiori.emotion.entity.Emotion;
import com.shiori.review.entity.ReviewStatus;
import com.shiori.review.repository.ReviewRepository;
import jakarta.persistence.EntityManager;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

@Service
public class BookEmotionStatsService {

    private final BookEmotionRepository
            bookEmotionRepository;
    private final ReviewRepository
            reviewRepository;
    private final EntityManager entityManager;

    public BookEmotionStatsService(
            BookEmotionRepository bookEmotionRepository,
            ReviewRepository reviewRepository,
            EntityManager entityManager
    ) {
        this.bookEmotionRepository =
                bookEmotionRepository;
        this.reviewRepository =
                reviewRepository;
        this.entityManager =
                entityManager;
    }

    /** 발행 리뷰 전체를 기준으로 도서 감정 비율을 다시 계산한다. */
    @Transactional
    public void refresh(Book book) {
        Objects.requireNonNull(book);

        entityManager.flush();

        int totalReviews = Math.toIntExact(
                reviewRepository
                        .countByBook_IdAndStatusAndDeletedAtIsNull(
                                book.getId(),
                                ReviewStatus.PUBLISHED
                        )
        );

        Map<Long, Integer> selectedCounts =
                loadSelectedCounts(book);

        Map<Long, BookEmotion> stats =
                loadExistingStats(book);

        createMissingStats(
                book,
                selectedCounts,
                stats
        );

        stats.forEach(
                (emotionId, stat) ->
                        stat.updateFromReviews(
                                selectedCounts.getOrDefault(
                                        emotionId,
                                        0
                                ),
                                totalReviews
                        )
        );
    }

    private Map<Long, Integer> loadSelectedCounts(
            Book book
    ) {
        Map<Long, Integer> counts =
                new HashMap<>();

        reviewRepository.countEmotions(
                book.getId(),
                ReviewStatus.PUBLISHED
        ).forEach(count ->
                counts.put(
                        count.getEmotionId(),
                        Math.toIntExact(
                                count.getSelectedCount()
                        )
                )
        );

        return counts;
    }

    private Map<Long, BookEmotion> loadExistingStats(
            Book book
    ) {
        return bookEmotionRepository
                .findByBook_Id(book.getId())
                .stream()
                .collect(
                        Collectors.toMap(
                                stat -> stat.getId()
                                        .getEmotionId(),
                                stat -> stat
                        )
                );
    }

    private void createMissingStats(
            Book book,
            Map<Long, Integer> selectedCounts,
            Map<Long, BookEmotion> stats
    ) {
        selectedCounts.keySet().forEach(
                emotionId ->
                        stats.computeIfAbsent(
                                emotionId,
                                id -> createStat(
                                        book,
                                        id
                                )
                        )
        );
    }

    private BookEmotion createStat(
            Book book,
            Long emotionId
    ) {
        Emotion emotion =
                entityManager.getReference(
                        Emotion.class,
                        emotionId
                );

        return bookEmotionRepository.save(
                BookEmotion.create(
                        book,
                        emotion
                )
        );
    }
}