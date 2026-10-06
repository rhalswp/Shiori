package com.shiori.book.repository;

import com.shiori.book.entity.Book;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import com.shiori.book.entity.BookAnalysisStatus;
import org.springframework.data.domain.Pageable;

import java.util.Collection;
import java.util.List;

public interface BookRepository extends JpaRepository<Book, Long> {

    @Query("""
            select book
            from Book book
            join fetch book.genre
            where book.id = :bookId
            """)
    Optional<Book> findDetailById(
            @Param("bookId") Long bookId
    );

    /** 같은 도서의 발행 통계가 동시에 계산되지 않도록 잠근다. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            select book
            from Book book
            where book.id = :bookId
            """)
    Optional<Book> findForUpdate(
            @Param("bookId") Long bookId
    );

    Optional<Book> findByIsbn(String isbn);

    @Query("""
        select book.id
        from Book book
        where book.aiAnalysisStatus in :statuses
        order by book.id
        """)
    List<Long> findAiReviewCandidateIds(
            @Param("statuses")
            Collection<BookAnalysisStatus> statuses,
            Pageable pageable
    );
}
