package com.shiori.book.service;

import com.shiori.book.entity.Book;
import com.shiori.book.entity.ShelfStatus;
import com.shiori.book.entity.UserBook;
import com.shiori.book.event.BookReportChangedEvent;
import com.shiori.book.repository.BookRepository;
import com.shiori.book.repository.BookStatsRepository;
import com.shiori.book.repository.UserBookRepository;
import com.shiori.global.exception.BusinessException;
import com.shiori.global.exception.ErrorCode;
import com.shiori.search.entity.SearchDocumentType;
import com.shiori.search.service.SearchIndexTaskEnqueueService;
import com.shiori.user.entity.User;
import com.shiori.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class BookWishService {

    private final UserRepository userRepository;
    private final BookRepository bookRepository;
    private final UserBookRepository userBookRepository;
    private final BookStatsRepository bookStatsRepository;
    private final SearchIndexTaskEnqueueService indexTaskService;
    private final ApplicationEventPublisher eventPublisher;

    @Transactional
    public void save(
            Long userId,
            Long bookId
    ) {
        User user = findUser(userId);
        Book book = findBook(bookId);

        UserBook userBook =
                userBookRepository.findForUpdate(
                        userId,
                        bookId
                ).orElse(null);

        if (userBook != null) {
            if (userBook.getShelfStatus()
                    == ShelfStatus.READ) {
                throw new BusinessException(
                        ErrorCode.ALREADY_READ
                );
            }

            return;
        }

        userBookRepository.save(
                UserBook.wish(user, book)
        );

        bookStatsRepository.incrementWishCount(
                bookId
        );

        indexTaskService.enqueue(
                SearchDocumentType.BOOK,
                bookId
        );

        eventPublisher.publishEvent(
                new BookReportChangedEvent(bookId)
        );
    }

    @Transactional
    public void remove(
            Long userId,
            Long bookId
    ) {
        findUser(userId);
        findBook(bookId);

        UserBook userBook =
                userBookRepository.findForUpdate(
                        userId,
                        bookId
                ).orElse(null);

        if (userBook == null
                || userBook.getShelfStatus()
                != ShelfStatus.WISH) {
            return;
        }

        userBookRepository.delete(userBook);

        bookStatsRepository
                .decrementWishCountIfPositive(
                        bookId
                );

        indexTaskService.enqueue(
                SearchDocumentType.BOOK,
                bookId
        );

        eventPublisher.publishEvent(
                new BookReportChangedEvent(bookId)
        );
    }

    private User findUser(Long userId) {
        User user = userRepository
                .findByIdForUpdate(userId)
                .orElseThrow(
                        () -> new BusinessException(
                                ErrorCode.USER_NOT_FOUND
                        )
                );

        if (user.getDeletedAt() != null) {
            throw new BusinessException(
                    ErrorCode.USER_NOT_FOUND
            );
        }

        return user;
    }

    private Book findBook(Long bookId) {
        return bookRepository.findForUpdate(bookId)
                .orElseThrow(
                        () -> new BusinessException(
                                ErrorCode.BOOK_NOT_FOUND
                        )
                );
    }
}