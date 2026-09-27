package com.shiori.review.service;

import com.shiori.book.entity.Book;
import com.shiori.book.repository.BookStatsRepository;
import com.shiori.book.service.BookEmotionStatsService;
import com.shiori.book.service.BookReadService;
import com.shiori.review.entity.Hashtag;
import com.shiori.review.repository.HashtagStatsRepository;
import com.shiori.user.entity.User;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class ReviewPublishEffectsService {

    private final BookReadService bookReadService;
    private final BookStatsRepository bookStatsRepository;
    private final HashtagStatsRepository hashtagStatsRepository;
    private final BookEmotionStatsService emotionStatsService;

    public ReviewPublishEffectsService(
            BookReadService bookReadService,
            BookStatsRepository bookStatsRepository,
            HashtagStatsRepository hashtagStatsRepository,
            BookEmotionStatsService emotionStatsService
    ) {
        this.bookReadService = bookReadService;
        this.bookStatsRepository = bookStatsRepository;
        this.hashtagStatsRepository = hashtagStatsRepository;
        this.emotionStatsService = emotionStatsService;
    }

    /** 리뷰 발행에 따른 서재와 통계를 반영한다. */
    @Transactional
    public void apply(
            User user,
            Book book,
            short rating,
            Set<Hashtag> hashtags,
            OffsetDateTime publishedAt
    ) {
        Objects.requireNonNull(user);
        Objects.requireNonNull(book);
        Objects.requireNonNull(hashtags);
        Objects.requireNonNull(publishedAt);

        bookReadService.markRead(
                user,
                book,
                publishedAt
        );

        bookStatsRepository
                .incrementPublishedReviewStats(
                        book.getId(),
                        rating
                );

        increaseHashtags(hashtags);

        emotionStatsService.refresh(book);
    }

    private void increaseHashtags(
            Set<Hashtag> hashtags
    ) {
        if (hashtags.isEmpty()) {
            return;
        }

        Set<Long> hashtagIds = hashtags.stream()
                .map(Hashtag::getId)
                .collect(Collectors.toSet());

        hashtagStatsRepository
                .incrementUsageCounts(hashtagIds);
    }
}