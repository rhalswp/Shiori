package com.shiori.book.service;

import com.shiori.book.entity.Book;
import com.shiori.book.entity.BookEmotion;
import com.shiori.book.repository.BookEmotionRepository;
import com.shiori.emotion.entity.Emotion;
import com.shiori.review.entity.ReviewStatus;
import com.shiori.review.repository.ReviewRepository;
import jakarta.persistence.EntityManager;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class BookEmotionStatsService {

    private final BookEmotionRepository bookEmotionRepository;
    private final ReviewRepository reviewRepository;
    private final EntityManager entityManager;

    /** 발행 리뷰 전체를 기준으로 책의 모든 감정 비율을 다시 계산한다. */
    @Transactional
    public void refresh(Book book) {
        Objects.requireNonNull(book);
        // 리뷰 상태와 연결 감정을 DB에 먼저 반영한 뒤 집계한다.
        entityManager.flush();
        int total = Math.toIntExact(reviewRepository
                .countByBook_IdAndStatusAndDeletedAtIsNull(
                        book.getId(), ReviewStatus.PUBLISHED));

        Map<Long, Integer> counts = new HashMap<>();
        for (ReviewRepository.EmotionCount count : reviewRepository.countEmotions(
                book.getId(), ReviewStatus.PUBLISHED)) {
            counts.put(count.getEmotionId(), Math.toIntExact(count.getPickedCount()));
        }

        Map<Long, BookEmotion> scores = bookEmotionRepository.findByBook_Id(book.getId())
                .stream().collect(Collectors.toMap(
                        score -> score.getId().getEmotionId(),
                        score -> score
                ));
        for (Long emotionId : counts.keySet()) {
            scores.computeIfAbsent(emotionId, id -> {
                Emotion emotion = entityManager.getReference(Emotion.class, id);
                return bookEmotionRepository.save(BookEmotion.create(book, emotion));
            });
        }
        // 새 감정뿐 아니라 기존 감정도 분모가 바뀌었으므로 다시 계산한다.
        scores.forEach((emotionId, score) ->
                score.updateFromReviews(counts.getOrDefault(emotionId, 0), total));
    }
}
