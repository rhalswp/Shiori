package com.shiori.book.repository;

import com.shiori.book.entity.UserBook;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import com.shiori.book.entity.ShelfStatus;

import java.util.Optional;
import java.time.OffsetDateTime;

public interface UserBookRepository
        extends JpaRepository<UserBook, Long> {

    Optional<UserBook> findByUser_IdAndBook_Id(
            Long userId,
            Long bookId
    );

    /** 리뷰 발행 중 서재 상태가 동시에 변경되지 않도록 잠근다. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            select userBook
            from UserBook userBook
            where userBook.user.id = :userId
              and userBook.book.id = :bookId
            """)
    Optional<UserBook> findForUpdate(
            @Param("userId") Long userId,
            @Param("bookId") Long bookId
    );

    long countByUser_IdAndShelfStatus(Long userId, ShelfStatus shelfStatus);

    @Query("""
        select count(userBook)
        from UserBook userBook
        where userBook.user.id = :userId
          and userBook.shelfStatus = :status
          and userBook.readAt >= :startAt
          and userBook.readAt < :endAt
        """)
    long countMonthlyReads(
            @Param("userId") Long userId,
            @Param("status") ShelfStatus status,
            @Param("startAt") OffsetDateTime startAt,
            @Param("endAt") OffsetDateTime endAt
    );

    @Query(
            value = """
                    select userBook
                    from UserBook userBook
                    join fetch userBook.book
                    where userBook.user.id = :userId
                      and userBook.shelfStatus = :status
                    order by userBook.createdAt desc,
                             userBook.id desc
                    """,
            countQuery = """
                    select count(userBook)
                    from UserBook userBook
                    where userBook.user.id = :userId
                      and userBook.shelfStatus = :status
                    """
    )
    Page<UserBook> findLibraryBooks(
            @Param("userId") Long userId,
            @Param("status") ShelfStatus status,
            Pageable pageable
    );

    @Query(
            value = """
                    select userBook
                    from UserBook userBook
                    join fetch userBook.book
                    where userBook.user.id = :userId
                      and userBook.shelfStatus = :status
                    order by userBook.readAt desc,
                             userBook.id desc
                    """,
            countQuery = """
                    select count(userBook)
                    from UserBook userBook
                    where userBook.user.id = :userId
                      and userBook.shelfStatus = :status
                    """
    )
    Page<UserBook> findReadLibraryBooks(
            @Param("userId") Long userId,
            @Param("status") ShelfStatus status,
            Pageable pageable
    );
}