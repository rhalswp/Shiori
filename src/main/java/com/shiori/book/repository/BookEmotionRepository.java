package com.shiori.book.repository;

import com.shiori.book.entity.BookEmotion;
import com.shiori.book.entity.BookEmotionId;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface BookEmotionRepository
        extends JpaRepository<BookEmotion, BookEmotionId> {

    List<BookEmotion> findByBook_Id(Long bookId);
}