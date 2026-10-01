package com.shiori.review.service;

import com.shiori.book.entity.Book;
import com.shiori.book.repository.BookStatsRepository;
import com.shiori.book.service.BookEmotionStatsService;
import com.shiori.review.entity.Hashtag;
import com.shiori.review.repository.HashtagStatsRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class ReviewUpdateEffectsService {

    private final BookStatsRepository bookStatsRepository;
    private final HashtagStatsRepository hashtagStatsRepository;
    private final BookEmotionStatsService emotionStatsService;

    public ReviewUpdateEffectsService(
            BookStatsRepository bookStatsRepository,
            HashtagStatsRepository hashtagStatsRepository,
            BookEmotionStatsService emotionStatsService
    ) {
        this.bookStatsRepository = bookStatsRepository;
        this.hashtagStatsRepository = hashtagStatsRepository;
        this.emotionStatsService = emotionStatsService;
    }

    /** 발행 리뷰 수정에 따른 도서 통계를 반영한다. */
    @Transactional
    public void apply(
            Book book,
            short previousRating,
            short updatedRating,
            Set<Hashtag> previousHashtags,
            Set<Hashtag> updatedHashtags,
            boolean emotionsChanged
    ) {
        updateRating(
                book.getId(),
                previousRating,
                updatedRating
        );

        updateHashtags(
                previousHashtags,
                updatedHashtags
        );

        if (emotionsChanged) {
            emotionStatsService.refresh(book);
        }
    }

    private void updateRating(
            Long bookId,
            short previousRating,
            short updatedRating
    ) {
        int difference =
                updatedRating - previousRating;

        if (difference == 0) {
            return;
        }

        bookStatsRepository.updatePublishedReviewRating(
                bookId,
                difference
        );
    }

    private void updateHashtags(
            Set<Hashtag> previousHashtags,
            Set<Hashtag> updatedHashtags
    ) {
        Set<Long> previousIds = toIds(previousHashtags);
        Set<Long> updatedIds = toIds(updatedHashtags);

        Set<Long> addedIds = new HashSet<>(updatedIds);
        addedIds.removeAll(previousIds);

        Set<Long> removedIds = new HashSet<>(previousIds);
        removedIds.removeAll(updatedIds);

        if (!addedIds.isEmpty()) {
            hashtagStatsRepository.incrementUsageCounts(
                    addedIds
            );
        }

        if (!removedIds.isEmpty()) {
            hashtagStatsRepository.decrementUsageCounts(
                    removedIds
            );
        }
    }

    private Set<Long> toIds(Set<Hashtag> hashtags) {
        return hashtags.stream()
                .map(Hashtag::getId)
                .collect(Collectors.toSet());
    }
}