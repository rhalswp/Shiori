package com.shiori.main.repository;

import com.shiori.main.entity.UserRecommendation;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

import java.time.OffsetDateTime;
import java.util.List;

public interface UserRecommendationRepository
        extends Repository<UserRecommendation, Long> {

    @Query("""
            select recommendation
            from UserRecommendation recommendation
            join fetch recommendation.book
            where recommendation.user.id = :userId
              and recommendation.expiresAt > :now
            order by recommendation.score desc, recommendation.id asc
            """)
    List<UserRecommendation> findActiveByUserId(
            @Param("userId") Long userId,
            @Param("now") OffsetDateTime now,
            Pageable pageable
    );

    @Query("""
            select recommendation
            from UserRecommendation recommendation
            join fetch recommendation.book book
            where recommendation.user.id = :userId
              and recommendation.user.deletedAt is null
              and recommendation.strategy in (
                  com.shiori.main.entity.RecommendationStrategy.PERSONAL,
                  com.shiori.main.entity.RecommendationStrategy.PREFERENCE
              )
              and not exists (
                  select userBook.id
                  from UserBook userBook
                  where userBook.user.id = :userId
                    and userBook.book.id = book.id
                    and userBook.shelfStatus = com.shiori.book.entity.ShelfStatus.READ
              )
              and not exists (
                  select review.id
                  from Review review
                  where review.user.id = :userId
                    and review.book.id = book.id
                    and review.status = com.shiori.review.entity.ReviewStatus.PUBLISHED
                    and review.deletedAt is null
              )
            order by recommendation.score desc, recommendation.id asc
            """)
    List<UserRecommendation> findStoredEligibleByUserId(
            @Param("userId") Long userId,
            Pageable pageable
    );

    @Query("""
        select recommendation
        from UserRecommendation recommendation
        join fetch recommendation.book book
        where recommendation.user.id = :userId
          and recommendation.user.deletedAt is null
          and recommendation.strategy in (
              com.shiori.main.entity.RecommendationStrategy.PERSONAL,
              com.shiori.main.entity.RecommendationStrategy.PREFERENCE
          )
          and (
              book.id = :readBookId
              or (
                  not exists (
                      select userBook.id
                      from UserBook userBook
                      where userBook.user.id = :userId
                        and userBook.book.id = book.id
                        and userBook.shelfStatus =
                            com.shiori.book.entity.ShelfStatus.READ
                  )
                  and not exists (
                      select review.id
                      from Review review
                      where review.user.id = :userId
                        and review.book.id = book.id
                        and review.status =
                            com.shiori.review.entity.ReviewStatus.PUBLISHED
                        and review.deletedAt is null
                  )
              )
          )
        order by recommendation.score desc, recommendation.id asc
        """)
    List<UserRecommendation> findEligibleBeforeRead(
            @Param("userId") Long userId,
            @Param("readBookId") Long readBookId,
            Pageable pageable
    );

    @Modifying
    @Query("""
        delete from UserRecommendation recommendation
        where recommendation.user.id = :userId
        """)
    int deleteByUserId(@Param("userId") Long userId);

    <S extends UserRecommendation> Iterable<S> saveAll(Iterable<S> recommendations);
}
