package com.shiori.book.repository;

import com.shiori.book.entity.UserBook;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface UserBookRepository extends JpaRepository<UserBook, Long> {

    /** 사용자의 서재에 해당 도서가 이미 있는지 조회한다. */
    Optional<UserBook> findByUser_IdAndBook_Id(Long userId, Long bookId);
}
