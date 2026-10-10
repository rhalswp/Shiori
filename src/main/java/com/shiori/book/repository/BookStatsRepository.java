package com.shiori.book.repository;

import com.shiori.book.entity.Book;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;

public interface BookStatsRepository
        extends Repository<Book, Long> {

    /** 리뷰 발행 집계를 DB에서 원자적으로 증가시킨다. */
    @Modifying(flushAutomatically = true)
    @Transactional
    @Query("""
            update Book book
            set book.reviewCount = book.reviewCount + 1,
                book.ratingCount = book.ratingCount + 1,
                book.ratingSum = book.ratingSum + :rating
            where book.id = :bookId
            """)
    int incrementPublishedReviewStats(
            @Param("bookId") Long bookId,
            @Param("rating") short rating
    );

    /** 발행 리뷰의 별점 변경분을 합계에 원자적으로 반영한다. */
    @Modifying(flushAutomatically = true)
    @Transactional
    @Query("""
            update Book book
            set book.ratingSum =
                    book.ratingSum + :ratingDifference
            where book.id = :bookId
            """)
    int updatePublishedReviewRating(
            @Param("bookId") Long bookId,
            @Param("ratingDifference")
            int ratingDifference
    );

    /** 발행 리뷰 통계를 음수가 되지 않도록 원자적으로 감소시킨다. */
    @Modifying(flushAutomatically = true)
    @Transactional
    @Query("""
        update Book book
        set book.reviewCount = book.reviewCount - 1,
            book.ratingCount = book.ratingCount - 1,
            book.ratingSum = book.ratingSum - :rating
        where book.id = :bookId
          and book.reviewCount > 0
          and book.ratingCount > 0
          and book.ratingSum >= :rating
        """)
    int decrementPublishedReviewStats(
            @Param("bookId") Long bookId,
            @Param("rating") short rating
    );

    /** 읽은 사용자 수를 DB에서 원자적으로 증가시킨다. */
    @Modifying(flushAutomatically = true)
    @Transactional
    @Query("""
            update Book book
            set book.readCount = book.readCount + 1
            where book.id = :bookId
            """)
    int incrementReadCount(
            @Param("bookId") Long bookId
    );

    /** 찜 수를 DB에서 원자적으로 증가시킨다. */
    @Modifying(flushAutomatically = true)
    @Transactional
    @Query("""
        update Book book
        set book.wishCount = book.wishCount + 1
        where book.id = :bookId
        """)
    int incrementWishCount(
            @Param("bookId") Long bookId
    );

    /** 찜 수가 1 이상일 때만 원자적으로 감소시킨다. */
    @Modifying(flushAutomatically = true)
    @Transactional
    @Query("""
            update Book book
            set book.wishCount = book.wishCount - 1
            where book.id = :bookId
              and book.wishCount > 0
            """)
    int decrementWishCountIfPositive(
            @Param("bookId") Long bookId
    );

    /** 조회수를 DB에서 원자적으로 증가시킨다. */
    @Modifying(flushAutomatically = true)
    @Transactional
    @Query("""
        update Book book
        set book.viewCount = book.viewCount + 1
        where book.id = :bookId
        """)
    int incrementViewCount(
            @Param("bookId") Long bookId
    );
}