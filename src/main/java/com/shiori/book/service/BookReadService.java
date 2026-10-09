package com.shiori.book.service;

import com.shiori.book.entity.Book;
import com.shiori.book.entity.ShelfStatus;
import com.shiori.book.entity.UserBook;
import com.shiori.book.event.BookReadCompletedEvent;
import com.shiori.book.repository.BookStatsRepository;
import com.shiori.book.repository.UserBookRepository;
import com.shiori.user.entity.User;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.util.Objects;

@Service
public class BookReadService {

    private final UserBookRepository userBookRepository;
    private final BookStatsRepository bookStatsRepository;
    private final ApplicationEventPublisher eventPublisher;

    public BookReadService(
            UserBookRepository userBookRepository,
            BookStatsRepository bookStatsRepository,
            ApplicationEventPublisher eventPublisher
    ) {
        this.userBookRepository = userBookRepository;
        this.bookStatsRepository = bookStatsRepository;
        this.eventPublisher = eventPublisher;
    }

    /** 리뷰 발행 시 도서를 읽음 상태로 한 번만 반영한다. */
    @Transactional
    public void markRead(
            User user,
            Book book,
            OffsetDateTime readAt
    ) {
        Objects.requireNonNull(user);
        Objects.requireNonNull(book);
        Objects.requireNonNull(readAt);

        UserBook userBook = userBookRepository.findForUpdate(
                user.getId(),
                book.getId()
        ).orElse(null);

        if (userBook == null) {
            userBookRepository.save(
                    UserBook.read(
                            user,
                            book,
                            readAt
                    )
            );

            bookStatsRepository.incrementReadCount(
                    book.getId()
            );

            eventPublisher.publishEvent(
                    new BookReadCompletedEvent(user.getId(), book.getId())
            );
            return;
        }

        ShelfStatus previousStatus =
                userBook.getShelfStatus();

        if (!userBook.markRead(readAt)) {
            return;
        }

        bookStatsRepository.incrementReadCount(
                book.getId()
        );

        if (previousStatus == ShelfStatus.WISH) {
            bookStatsRepository
                    .decrementWishCountIfPositive(
                            book.getId()
                    );
        }

        eventPublisher.publishEvent(
                new BookReadCompletedEvent(user.getId(), book.getId())
        );
    }
}