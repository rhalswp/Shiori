package com.shiori.book.repository;

import com.shiori.book.entity.BookEmotion;
import com.shiori.book.entity.BookEmotionId;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface BookEmotionRepository extends JpaRepository<BookEmotion, BookEmotionId> {

    /** 책에 저장된 AI·리뷰 감정 점수 행을 모두 조회한다. */
    List<BookEmotion> findByBook_Id(Long bookId);
}
