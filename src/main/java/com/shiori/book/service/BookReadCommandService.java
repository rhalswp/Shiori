package com.shiori.book.service;

import com.shiori.book.dto.response.BookReadResponse;
import com.shiori.book.entity.Book;
import com.shiori.book.entity.UserBook;
import com.shiori.book.repository.BookRepository;
import com.shiori.global.exception.BusinessException;
import com.shiori.global.exception.ErrorCode;
import com.shiori.user.entity.User;
import com.shiori.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.time.ZoneId;

@Service
@RequiredArgsConstructor
public class BookReadCommandService {

    private static final ZoneId SEOUL_ZONE =
            ZoneId.of("Asia/Seoul");

    private final UserRepository userRepository;
    private final BookRepository bookRepository;
    private final BookReadService bookReadService;

    @Transactional
    public BookReadResponse markRead(
            Long userId,
            Long bookId
    ) {
        User user = findUser(userId);
        Book book = findBook(bookId);

        UserBook userBook = bookReadService.markRead(
                user,
                book,
                OffsetDateTime.now(SEOUL_ZONE)
        );

        return BookReadResponse.read(
                userBook.getReadAt()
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
        return bookRepository
                .findForUpdate(bookId)
                .orElseThrow(
                        () -> new BusinessException(
                                ErrorCode.BOOK_NOT_FOUND
                        )
                );
    }
}