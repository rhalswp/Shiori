package com.shiori.review.service;

import com.shiori.book.entity.Book;
import com.shiori.book.repository.BookStatsRepository;
import com.shiori.book.service.BookReadService;
import com.shiori.user.entity.User;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.util.Objects;

@Service
public class ReviewPublishEffectsService {

    private final BookReadService bookReadService;
    private final BookStatsRepository bookStatsRepository;

    public ReviewPublishEffectsService(
            BookReadService bookReadService,
            BookStatsRepository bookStatsRepository
    ) {
        this.bookReadService = bookReadService;
        this.bookStatsRepository = bookStatsRepository;
    }

    /** 리뷰 발행에 따른 서재와 도서 통계를 반영한다. */
    @Transactional
    public void apply(
            User user,
            Book book,
            short rating,
            OffsetDateTime publishedAt
    ) {
        Objects.requireNonNull(user);
        Objects.requireNonNull(book);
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
    }
}