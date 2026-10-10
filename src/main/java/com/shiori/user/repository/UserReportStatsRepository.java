package com.shiori.user.repository;

import com.shiori.review.entity.Review;
import com.shiori.review.entity.ReviewStatus;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

import java.time.OffsetDateTime;
import java.util.List;

public interface UserReportStatsRepository extends Repository<Review, Long> {

    @Query("""
            select review.id from Review review
            where review.user.id = :userId and review.status = :status
              and review.deletedAt is null
            order by review.id
            """)
    List<Long> findPublishedReviewIds(@Param("userId") Long userId,
                                      @Param("status") ReviewStatus status);

    // 한국 시간의 월 경계를 DB에서도 동일하게 적용
    @Query(value = """
            select to_char(read_at at time zone 'Asia/Seoul', 'YYYY-MM') as month,
                   count(*) as count
            from user_books
            where user_id = :userId and shelf_status = 'READ'
              and read_at >= :from and read_at < :until
            group by to_char(read_at at time zone 'Asia/Seoul', 'YYYY-MM')
            order by month
            """, nativeQuery = true)
    List<MonthlyGroup> findMonthlyReads(@Param("userId") Long userId,
                                       @Param("from") OffsetDateTime from,
                                       @Param("until") OffsetDateTime until);

    @Query("""
            select emotion.id as id, emotion.name as name, count(review.id) as count
            from Review review join review.emotions emotion
            where review.user.id = :userId and review.status = :status
              and review.deletedAt is null
            group by emotion.id, emotion.name
            order by count(review.id) desc, emotion.id asc
            """)
    List<CountGroup> findEmotionGroups(@Param("userId") Long userId,
                                      @Param("status") ReviewStatus status);

    @Query("""
            select genre.id as id, genre.name as name, count(review.id) as count
            from Review review join review.book book join book.genre genre
            where review.user.id = :userId and review.status = :status
              and review.deletedAt is null
            group by genre.id, genre.name
            order by count(review.id) desc, genre.id asc
            """)
    List<CountGroup> findGenreGroups(@Param("userId") Long userId,
                                    @Param("status") ReviewStatus status);

    @Query("""
            select tag.id as id, tag.name as name, count(review.id) as count
            from Review review join review.hashtags tag
            where review.user.id = :userId and review.status = :status
              and review.deletedAt is null and review.publishedAt >= :from
              and review.publishedAt <= :until
            group by tag.id, tag.name
            order by count(review.id) desc, tag.id asc
            """)
    List<CountGroup> findRecentKeywords(@Param("userId") Long userId,
                                       @Param("status") ReviewStatus status,
                                       @Param("from") OffsetDateTime from,
                                       @Param("until") OffsetDateTime until,
                                       Pageable pageable);

    interface MonthlyGroup {
        String getMonth();
        long getCount();
    }

    interface CountGroup {
        Long getId();
        String getName();
        long getCount();
    }
}
