package com.shiori.book.repository;

import com.shiori.book.entity.Book;
import com.shiori.book.entity.BookEmotion;
import com.shiori.book.entity.ShelfStatus;
import com.shiori.review.entity.ReviewStatus;
import com.shiori.user.entity.Gender;
import com.shiori.user.entity.UserRole;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface BookReportRepository extends Repository<Book, Long> {

    @Query("""
            select reader.birthYear as birthYear, reader.gender as gender,
                   count(entry.id) as readerCount
            from UserBook entry join entry.user reader
            where entry.book.id = :bookId and entry.shelfStatus = :status
              and reader.deletedAt is null and reader.role <> :excludedRole
            group by reader.birthYear, reader.gender
            """)
    List<ReaderGroup> findReaderGroups(
            @Param("bookId") Long bookId, @Param("status") ShelfStatus status,
            @Param("excludedRole") UserRole excludedRole
    );

    @Query("""
            select score from BookEmotion score join fetch score.emotion
            where score.book.id = :bookId
            order by score.mergedScore desc, score.emotion.id asc
            """)
    List<BookEmotion> findEmotionScores(@Param("bookId") Long bookId);

    @Query("""
            select count(review.id) as reviewCount,
                   count(review.rating) as ratingCount,
                   coalesce(sum(review.rating), 0) as ratingSum,
                   coalesce(sum(review.likeCount), 0) as likeCount,
                   coalesce(sum(case when review.user.role = :aiRole then 1 else 0 end), 0)
                       as aiReviewCount
            from Review review
            where review.book.id = :bookId and review.status = :status
              and review.deletedAt is null
            """)
    ReviewAggregate findReviewAggregate(
            @Param("bookId") Long bookId, @Param("status") ReviewStatus status,
            @Param("aiRole") UserRole aiRole
    );

    @Query("""
            select review.rating as score, count(review.id) as reviewCount
            from Review review
            where review.book.id = :bookId and review.status = :status
              and review.deletedAt is null and review.rating is not null
            group by review.rating order by review.rating
            """)
    List<RatingGroup> findRatingGroups(
            @Param("bookId") Long bookId, @Param("status") ReviewStatus status
    );

    @Query("""
            select tag.id as id, tag.name as name, count(review.id) as reviewCount
            from Review review join review.hashtags tag
            where review.book.id = :bookId and review.status = :status
              and review.deletedAt is null
            group by tag.id, tag.name
            order by count(review.id) desc, tag.id asc
            """)
    List<HashtagGroup> findTopHashtags(
            @Param("bookId") Long bookId, @Param("status") ReviewStatus status,
            Pageable pageable
    );

    interface ReaderGroup {
        Short getBirthYear();
        Gender getGender();
        long getReaderCount();
    }

    interface ReviewAggregate {
        long getReviewCount();
        long getRatingCount();
        long getRatingSum();
        long getLikeCount();
        long getAiReviewCount();
    }

    interface RatingGroup {
        Short getScore();
        long getReviewCount();
    }

    interface HashtagGroup {
        Long getId();
        String getName();
        long getReviewCount();
    }
}
