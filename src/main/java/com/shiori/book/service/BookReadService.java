package com.shiori.book.service;

import com.shiori.book.entity.Book;
import com.shiori.book.entity.ShelfStatus;
import com.shiori.book.entity.UserBook;
import com.shiori.book.repository.UserBookRepository;
import com.shiori.user.entity.User;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.util.Objects;

@Service
@RequiredArgsConstructor
public class BookReadService {

    private final UserBookRepository userBookRepository;

    /** 리뷰 발행 시 기존 서재 상태를 확인하고 읽음으로 한 번만 집계한다. */
    @Transactional
    public void markRead(User user, Book book, OffsetDateTime at) {
        Objects.requireNonNull(user);
        Objects.requireNonNull(book);
        Objects.requireNonNull(at);

        UserBook entry = userBookRepository.findByUser_IdAndBook_Id(
                user.getId(), book.getId()
        ).orElse(null);

        if (entry == null) {
            userBookRepository.save(UserBook.read(user, book, at));
            book.increaseReadCount();
            return;
        }

        ShelfStatus previousStatus = entry.getShelfStatus();
        if (entry.markRead(at)) {
            book.increaseReadCount();
            // 읽고 싶은 책에서 이동한 경우에만 찜 집계를 줄인다.
            if (previousStatus == ShelfStatus.WISH) {
                book.decreaseWishCount();
            }
        }
    }
}
