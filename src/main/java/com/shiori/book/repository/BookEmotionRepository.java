package com.shiori.book.repository;

import com.shiori.book.entity.BookEmotion;
import com.shiori.book.entity.BookEmotionId;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import java.util.Collection;

import java.util.List;

public interface BookEmotionRepository extends JpaRepository<BookEmotion, BookEmotionId> {

    @Query("""
            select bookEmotion
            from BookEmotion bookEmotion
            join fetch bookEmotion.emotion
            """)
    List<BookEmotion> findAllWithEmotion();

    /** 도서에 저장된 감정 통계를 모두 조회한다. */
    List<BookEmotion> findByBook_Id(Long bookId);

    List<BookEmotion>
    findTop3ByBook_IdOrderByMergedScoreDescEmotion_IdAsc(
            Long bookId
    );

    List<BookEmotion> findByBook_IdIn(Collection<Long> bookIds);
}