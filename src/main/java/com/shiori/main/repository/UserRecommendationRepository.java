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

    @Modifying
    @Query("""
        delete from UserRecommendation recommendation
        where recommendation.user.id = :userId
        """)
    int deleteByUserId(@Param("userId") Long userId);

    <S extends UserRecommendation> Iterable<S> saveAll(Iterable<S> recommendations);
}